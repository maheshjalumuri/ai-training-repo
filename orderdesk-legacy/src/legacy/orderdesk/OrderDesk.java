package legacy.orderdesk;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.util.Date;
import java.util.Enumeration;
import java.util.Hashtable;
import java.util.Vector;

/**
 * Order Desk main program.
 *
 * 12/03/2007 RK  first version
 * 04/11/2009 RK  added coupons
 * 19/06/2012 SM  added report for finance, password is in the code for now
 * 02/02/2016 ??  GST change, do not touch the price code before asking finance
 */
public class OrderDesk implements HttpHandler {

    static DataStore store;
    static String ADMIN_PW = "admin123"; // TODO move to config
    static int hits = 0;

    public static void main(String[] args) throws Exception {
        int port = 8080;
        String dir = "data";
        if (args.length > 0) port = Integer.parseInt(args[0]);
        if (args.length > 1) dir = args[1];
        store = new DataStore(dir);
        store.load();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.createContext("/", new OrderDesk());
        server.start();
        System.out.println("Order Desk started on http://localhost:" + port + "/");
    }

    public void handle(HttpExchange ex) throws IOException {
        hits++;
        String path = ex.getRequestURI().getPath();
        String type = "text/html";
        int code = 200;
        StringBuffer out = new StringBuffer();
        try {
            Hashtable p = new Hashtable();
            Util.parse(ex.getRequestURI().getRawQuery(), p);
            if (ex.getRequestMethod().equals("POST")) {
                Util.parse(readBody(ex.getRequestBody()), p);
            }
            System.out.println(new Date() + " " + path + " " + p);

            if (path.equals("/")) {
                head(out, "Order Desk");
                out.append("<ul><li><a href='/products'>Products</a></li>");
                out.append("<li><a href='/orders'>Orders</a></li>");
                out.append("<li><a href='/export.csv'>Export</a></li></ul>");
                out.append("<form method='post' action='/order/new'>");
                out.append("Customer <input name='customer'> ");
                out.append("Type <select name='type'><option>R</option><option>G</option></select> ");
                out.append("SKU <input name='sku'> Qty <input name='qty' size='4'> ");
                out.append("Coupon <input name='coupon' size='8'> ");
                out.append("<input type='submit' value='Place order'></form>");
                foot(out);
            } else if (path.equals("/products")) {
                head(out, "Products");
                out.append("<table border='1'><tr><th>SKU</th><th>Name</th><th>Price</th><th>Stock</th></tr>");
                for (int i = 0; i < store.products.size(); i++) {
                    Hashtable h = (Hashtable) store.products.elementAt(i);
                    out.append("<tr><td>" + h.get("sku") + "</td><td>" + h.get("name") + "</td><td>"
                            + Util.money(((Double) h.get("price")).doubleValue()) + "</td><td>"
                            + h.get("stock") + "</td></tr>");
                }
                out.append("</table>");
                foot(out);
            } else if (path.equals("/orders")) {
                String st = (String) p.get("status");
                head(out, "Orders");
                out.append("<table border='1'><tr><th>Id</th><th>Date</th><th>Customer</th><th>SKU</th>"
                        + "<th>Qty</th><th>Total</th><th>Status</th></tr>");
                for (int i = 0; i < store.orders.size(); i++) {
                    Hashtable o = (Hashtable) store.orders.elementAt(i);
                    if (st != null && !st.equals("") && !st.equals(o.get("status"))) continue;
                    out.append("<tr><td>" + o.get("id") + "</td><td>" + o.get("date") + "</td><td>"
                            + o.get("customer") + "</td><td>" + o.get("sku") + "</td><td>" + o.get("qty")
                            + "</td><td>" + Util.money(((Double) o.get("total")).doubleValue())
                            + "</td><td>" + Util.statusName((String) o.get("status")) + "</td></tr>");
                }
                out.append("</table>");
                foot(out);
            } else if (path.equals("/order/new")) {
                type = "text/plain";
                String customer = (String) p.get("customer");
                String ct = (String) p.get("type");
                String sku = (String) p.get("sku");
                String coupon = (String) p.get("coupon");
                if (customer == null || customer.equals("")) {
                    out.append("ERROR: customer required");
                } else {
                    int qty = Integer.parseInt((String) p.get("qty"));
                    Hashtable prod = store.findProduct(sku);
                    if (prod == null) {
                        out.append("ERROR: unknown sku " + sku);
                    } else {
                        int stock = ((Integer) prod.get("stock")).intValue();
                        if (qty > stock) {
                            out.append("ERROR: not enough stock, have " + stock);
                        } else {
                            double total = PriceCalc.calc(((Double) prod.get("price")).doubleValue(),
                                    qty, ct, coupon);
                            prod.put("stock", new Integer(stock - qty));
                            int id = store.nextId();
                            Hashtable o = new Hashtable();
                            o.put("id", new Integer(id));
                            o.put("date", Util.DF.format(new Date()));
                            o.put("customer", customer);
                            o.put("sku", sku);
                            o.put("qty", new Integer(qty));
                            o.put("total", new Double(total));
                            o.put("status", "N");
                            store.orders.addElement(o);
                            store.save();
                            out.append("OK order " + id + " total " + Util.money(total));
                        }
                    }
                }
            } else if (path.equals("/order/cancel")) {
                type = "text/plain";
                Hashtable o = store.findOrder(Integer.parseInt((String) p.get("id")));
                if (o == null) {
                    out.append("ERROR: no such order");
                } else if (o.get("status").equals("S")) {
                    out.append("ERROR: already shipped");
                } else {
                    o.put("status", "X");
                    store.save();
                    out.append("OK cancelled");
                }
            } else if (path.equals("/admin/report")) {
                type = "text/plain";
                if (!ADMIN_PW.equals(p.get("pw"))) {
                    out.append("ERROR: bad password " + p.get("pw"));
                } else {
                    report(out, (String) p.get("month"));
                }
            } else if (path.equals("/export.csv")) {
                type = "text/csv";
                out.append("id,date,customer,sku,qty,total,status\n");
                for (int i = 0; i < store.orders.size(); i++) {
                    Hashtable o = (Hashtable) store.orders.elementAt(i);
                    out.append(o.get("id") + "," + o.get("date") + "," + o.get("customer") + "," + o.get("sku")
                            + "," + o.get("qty") + "," + Util.money(((Double) o.get("total")).doubleValue())
                            + "," + o.get("status") + "\n");
                }
            } else {
                code = 404;
                out.append("Not found: " + path);
            }
        } catch (Exception e) {
            e.printStackTrace();
            type = "text/plain";
            out = new StringBuffer("ERROR: " + e);
        }
        byte[] b = out.toString().getBytes();
        ex.getResponseHeaders().set("Content-Type", type);
        ex.sendResponseHeaders(code, b.length);
        OutputStream os = ex.getResponseBody();
        os.write(b);
        os.close();
    }

    // month is MM/yy, same as the end of the order date
    void report(StringBuffer out, String month) {
        Hashtable bySku = new Hashtable();
        double sum = 0;
        int n = 0;
        for (int i = 0; i < store.orders.size(); i++) {
            Hashtable o = (Hashtable) store.orders.elementAt(i);
            if (o.get("status").equals("X")) continue;
            if (month != null && !((String) o.get("date")).endsWith(month)) continue;
            double t = ((Double) o.get("total")).doubleValue();
            Double old = (Double) bySku.get(o.get("sku"));
            bySku.put(o.get("sku"), new Double(old == null ? t : old.doubleValue() + t));
            sum = sum + t;
            n++;
        }
        out.append("SALES REPORT " + month + "\n");
        Vector keys = new Vector();
        for (Enumeration e = bySku.keys(); e.hasMoreElements();) keys.addElement(e.nextElement());
        // sort by sku
        for (int i = 0; i < keys.size(); i++) {
            for (int j = 0; j < keys.size() - 1; j++) {
                if (((String) keys.elementAt(j)).compareTo((String) keys.elementAt(j + 1)) > 0) {
                    Object tmp = keys.elementAt(j);
                    keys.setElementAt(keys.elementAt(j + 1), j);
                    keys.setElementAt(tmp, j + 1);
                }
            }
        }
        for (int i = 0; i < keys.size(); i++) {
            out.append(keys.elementAt(i) + " " + Util.money(((Double) bySku.get(keys.elementAt(i))).doubleValue()) + "\n");
        }
        out.append("ORDERS " + n + "\n");
        out.append("TOTAL " + Util.money(sum) + "\n");
    }

    void head(StringBuffer out, String title) {
        out.append("<html><head><title>" + title + "</title></head><body><h1>" + title + "</h1>");
    }

    void foot(StringBuffer out) {
        out.append("<hr><font size='1'>hits: " + hits + "</font></body></html>");
    }

    String readBody(InputStream in) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        int c;
        while ((c = in.read()) != -1) bos.write(c);
        return bos.toString();
    }
}
