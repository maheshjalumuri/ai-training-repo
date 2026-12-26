package legacy.orderdesk;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.Hashtable;
import java.util.StringTokenizer;
import java.util.Vector;

/** Loads and saves the pipe files. Everything is kept in memory. */
public class DataStore {

    public Vector products = new Vector();
    public Vector orders = new Vector();
    String dir;

    public DataStore(String dir) {
        this.dir = dir;
    }

    public void load() {
        try {
            BufferedReader r = new BufferedReader(new FileReader(dir + "/products.dat"));
            String line;
            while ((line = r.readLine()) != null) {
                if (line.trim().length() == 0) continue;
                StringTokenizer t = new StringTokenizer(line, "|");
                Hashtable h = new Hashtable();
                h.put("sku", t.nextToken());
                h.put("name", t.nextToken());
                h.put("price", new Double(t.nextToken()));
                h.put("stock", new Integer(t.nextToken()));
                products.addElement(h);
            }
            r = new BufferedReader(new FileReader(dir + "/orders.dat"));
            while ((line = r.readLine()) != null) {
                if (line.trim().length() == 0) continue;
                StringTokenizer t = new StringTokenizer(line, "|");
                Hashtable h = new Hashtable();
                h.put("id", new Integer(t.nextToken()));
                h.put("date", t.nextToken());
                h.put("customer", t.nextToken());
                h.put("sku", t.nextToken());
                h.put("qty", new Integer(t.nextToken()));
                h.put("total", new Double(t.nextToken()));
                h.put("status", t.nextToken());
                orders.addElement(h);
            }
        } catch (Exception e) {
            System.out.println("load problem " + e);
        }
    }

    public void save() {
        try {
            FileWriter w = new FileWriter(dir + "/products.dat");
            for (int i = 0; i < products.size(); i++) {
                Hashtable h = (Hashtable) products.elementAt(i);
                w.write(h.get("sku") + "|" + h.get("name") + "|" + h.get("price") + "|" + h.get("stock") + "\n");
            }
            w.close();
            w = new FileWriter(dir + "/orders.dat");
            for (int i = 0; i < orders.size(); i++) {
                Hashtable h = (Hashtable) orders.elementAt(i);
                w.write(h.get("id") + "|" + h.get("date") + "|" + h.get("customer") + "|" + h.get("sku") + "|"
                        + h.get("qty") + "|" + h.get("total") + "|" + h.get("status") + "\n");
            }
            w.close();
        } catch (Exception e) {
            // ignore
        }
    }

    public Hashtable findProduct(String sku) {
        for (int i = 0; i < products.size(); i++) {
            Hashtable h = (Hashtable) products.elementAt(i);
            if (h.get("sku").equals(sku)) return h;
        }
        return null;
    }

    public Hashtable findOrder(int id) {
        for (int i = 0; i < orders.size(); i++) {
            Hashtable h = (Hashtable) orders.elementAt(i);
            if (((Integer) h.get("id")).intValue() == id) return h;
        }
        return null;
    }

    public int nextId() {
        int max = 0;
        for (int i = 0; i < orders.size(); i++) {
            int id = ((Integer) ((Hashtable) orders.elementAt(i)).get("id")).intValue();
            if (id > max) max = id;
        }
        return max + 1;
    }
}
