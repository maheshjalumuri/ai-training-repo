import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Black-box check of the behaviour a rewrite must keep. It only talks HTTP, so the
 * same file runs against the legacy app and the modernized one.
 *
 *   java -cp build BaselineCheck                        starts the legacy app on a copy of data/
 *   java -cp build BaselineCheck http://localhost:8081  checks an app you started yourself,
 *                                                       which must hold fresh seed data
 */
public class BaselineCheck {

    static String base;
    static int failed = 0;
    static int passed = 0;

    public static void main(String[] args) throws Exception {
        Process app = null;
        try {
            if (args.length > 0) {
                base = args[0].replaceAll("/+$", "");
            } else {
                Path tmp = Files.createTempDirectory("orderdesk");
                Files.copy(Paths.get("data/products.dat"), tmp.resolve("products.dat"));
                Files.copy(Paths.get("data/orders.dat"), tmp.resolve("orders.dat"));
                java.net.ServerSocket s = new java.net.ServerSocket(0);
                int port = s.getLocalPort();
                s.close();
                base = "http://localhost:" + port;
                String java = System.getProperty("java.home") + File.separator + "bin" + File.separator + "java";
                app = new ProcessBuilder(java, "-cp", System.getProperty("java.class.path"),
                        "legacy.orderdesk.OrderDesk", String.valueOf(port), tmp.toString())
                        .redirectErrorStream(true)
                        .redirectOutput(tmp.resolve("app.log").toFile()).start();
                waitForApp();
            }
            run();
        } finally {
            if (app != null) app.destroy();
        }
        System.out.println(passed + " passed, " + failed + " failed");
        System.exit(failed == 0 ? 0 : 1);
    }

    static void run() throws Exception {
        has("product list", get("/products"), "<td>KB-100</td><td>Keyboard</td><td>799.00</td><td>40</td>");
        has("order list", get("/orders"), "<td>1004</td><td>02/04/19</td><td>Northline School</td>");
        String shipped = get("/orders?status=S");
        has("status filter keeps shipped", shipped, "<td>1001</td>");
        hasNot("status filter drops new", shipped, "<td>1004</td>");
        has("report skips cancelled", get("/admin/report?pw=admin123&month=03/19"),
                "SALES REPORT 03/19\nCB-300 400.46\nKB-100 1885.64\nORDERS 2\nTOTAL 2286.10\n");
        has("report needs password", get("/admin/report?pw=wrong&month=03/19"), "ERROR: bad password");

        // price rules
        order("small order pays shipping", "R", "CB-300", 1, "", "OK order 1005 total 166.82");
        order("coupon above 100", "R", "CB-300", 5, "SAVE10", "OK order 1006 total 622.30");
        order("coupon ignored at or below 100", "R", "CB-300", 1, "SAVE10", "OK order 1007 total 166.82");
        order("9 units, no volume discount", "R", "CB-300", 9, "", "OK order 1008 total 1051.38");
        order("10 units, 5 percent", "R", "CB-300", 10, "", "OK order 1009 total 1109.79");
        order("50 units, 10 percent", "R", "CB-300", 50, "", "OK order 1010 total 5256.90");
        order("gold customer", "G", "KB-100", 1, "", "OK order 1011 total 914.54");
        order("gold, volume and coupon", "G", "MS-200", 10, "save10", "OK order 1012 total 3788.56");

        // stock and validation
        has("stock went down", get("/products"), "<td>KB-100</td><td>Keyboard</td><td>799.00</td><td>39</td>");
        order("not enough stock", "R", "MN-400", 9, "", "ERROR: not enough stock, have 8");
        order("unknown sku", "R", "ZZ-999", 1, "", "ERROR: unknown sku ZZ-999");
        has("customer required", post("/order/new", "customer=&type=R&sku=CB-300&qty=1"), "ERROR: customer required");

        // cancel
        has("cancel new order", post("/order/cancel", "id=1004"), "OK cancelled");
        has("cancelled order is listed", get("/orders?status=X"), "<td>1004</td>");
        has("cannot cancel shipped", post("/order/cancel", "id=1001"), "ERROR: already shipped");
        has("cancel unknown order", post("/order/cancel", "id=9999"), "ERROR: no such order");

        String csv = get("/export.csv");
        has("csv header", csv, "id,date,customer,sku,qty,total,status\n");
        has("csv row", csv, "1002,11/03/19,Blue Finch Cafe,CB-300,3,400.46,S\n");
    }

    static void order(String name, String type, String sku, int qty, String coupon, String want) throws Exception {
        has(name, post("/order/new", "customer=Check&type=" + type + "&sku=" + sku + "&qty=" + qty
                + "&coupon=" + coupon), want);
    }

    static void has(String name, String body, String want) {
        report(name, body.replace("\r\n", "\n").contains(want), "wanted: " + want + "\n     got: " + body);
    }

    static void hasNot(String name, String body, String bad) {
        report(name, !body.contains(bad), "did not want: " + bad);
    }

    static void report(String name, boolean ok, String detail) {
        System.out.println((ok ? "PASS " : "FAIL ") + name);
        if (ok) {
            passed++;
        } else {
            failed++;
            System.out.println("     " + detail);
        }
    }

    static void waitForApp() throws Exception {
        for (int i = 0; i < 100; i++) {
            try {
                get("/");
                return;
            } catch (java.net.ConnectException e) {
                Thread.sleep(100);
            }
        }
        throw new IllegalStateException("app did not start at " + base);
    }

    static String get(String path) throws Exception {
        return send("GET", path, null);
    }

    static String post(String path, String form) throws Exception {
        return send("POST", path, form);
    }

    static String send(String method, String path, String form) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(base + path).openConnection();
        c.setRequestMethod(method);
        if (form != null) {
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
            c.getOutputStream().write(form.getBytes("UTF-8"));
        }
        InputStream in = c.getResponseCode() >= 400 ? c.getErrorStream() : c.getInputStream();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        if (in != null) {
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
        }
        return out.toString("UTF-8");
    }
}
