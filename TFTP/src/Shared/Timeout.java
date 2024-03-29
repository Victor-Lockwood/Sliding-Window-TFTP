package Shared;

/**
 * Created following DL's course notes description of EWMA.  Those aren't publicly available, but you can read up here:
 * https://www.itl.nist.gov/div898/handbook/pmc/section3/pmc324.htm
 */
public class Timeout {

    //TIME VALUES ARE IN MILLISECONDS
    public static double SRTT = 1000;

    public static double RTTVAR = SRTT / 2;

    public static final double K = 4;

    public static final double G = 17;

    public static final double alpha = (double) 1 / 8;

    public static final double beta = (double) 1 / 4;

    public static double RTO = SRTT + Math.max(K * RTTVAR, G);

    public static double updateTimeout(double RTT) {
        SRTT = RTT * alpha + SRTT * (1 - alpha);
        RTTVAR = Math.abs(RTT - SRTT) * beta + RTTVAR * (1 - beta);

        RTO = SRTT + Math.max(K * RTTVAR, G);

        //System.out.println("RTO: " + RTO);
        return RTO;
    }

}
