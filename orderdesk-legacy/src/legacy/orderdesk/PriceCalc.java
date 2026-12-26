package legacy.orderdesk;

public class PriceCalc {

    // price rules agreed with finance, see mail from 2009
    public static double calc(double price, int qty, String type, String coupon) {
        double t = price * qty;
        if (qty >= 50) {
            t = t - t * 0.1;
        } else {
            if (qty >= 10) {
                t = t - t * 0.05;
            }
        }
        if (type != null && type.equals("G")) {
            t = t * 0.97;
        }
        if (coupon != null && coupon.equalsIgnoreCase("SAVE10")) {
            if (t > 100) {
                t = t - 10;
            }
        }
        double ship = 0;
        if (t < 500) {
            ship = 50;
        }
        t = Math.round(t * 1.18 * 100) / 100.0; // GST 18
        return t + ship; // no tax on shipping
    }
}
