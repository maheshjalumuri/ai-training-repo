package legacy.orderdesk;

import java.net.URLDecoder;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.Hashtable;
import java.util.StringTokenizer;

public class Util {

    public static SimpleDateFormat DF = new SimpleDateFormat("dd/MM/yy");
    static DecimalFormat MF = new DecimalFormat("0.00");

    public static String money(double d) {
        return MF.format(d);
    }

    public static void parse(String q, Hashtable p) {
        if (q == null) return;
        StringTokenizer t = new StringTokenizer(q, "&");
        while (t.hasMoreTokens()) {
            String s = t.nextToken();
            int i = s.indexOf("=");
            if (i > 0) p.put(s.substring(0, i), URLDecoder.decode(s.substring(i + 1)));
        }
    }

    public static String statusName(String s) {
        if (s.equals("N")) return "New";
        else if (s.equals("S")) return "Shipped";
        else if (s.equals("X")) return "Cancelled";
        else return "???";
    }
}
