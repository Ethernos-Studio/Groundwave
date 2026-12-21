/*
 * Recovered by CFR decompilation from the corresponding HamRadio 3.1/3.2 JAR.
 * Treat as recovered source: do not change logic here without a golden
 * regression test and an upstream-source comparison.
 */
package dev.groundwave.orbit;

import java.sql.Timestamp;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.TimeZone;

public class TLE {
    protected ElsetRec rec = null;
    protected String line1 = null;
    protected String line2 = null;
    protected String intlid = null;
    protected String objectID = null;
    protected Date epoch = null;
    protected double ndot = 0.0;
    protected double nddot = 0.0;
    protected double bstar = 0.0;
    protected int elnum = 0;
    protected double incDeg = 0.0;
    protected double raanDeg = 0.0;
    protected double ecc = 0.0;
    protected double argpDeg = 0.0;
    protected double maDeg = 0.0;
    protected double n = 0.0;
    protected int revnum = 0;
    protected String parseErrors = null;
    protected int sgp4Error = 0;

    public TLE() {
    }

    public TLE(String line1, String line2) {
        this.parseLines(line1, line2);
    }

    public double[][] getRV(Date d) {
        double t = d.getTime();
        t -= (double)this.epoch.getTime();
        return this.getRV(t /= 60000.0);
    }

    public double[][] getRV(double minutesAfterEpoch) {
        double[] r = new double[3];
        double[] v = new double[3];
        this.rec.error = 0;
        SGP4.sgp4(this.rec, minutesAfterEpoch, r, v);
        this.sgp4Error = this.rec.error;
        double[][] out = new double[][]{r, v};
        return out;
    }

    public int getSgp4Error() {
        return this.sgp4Error;
    }

    public ElsetRec getElsetRec() {
        return this.rec;
    }

    public void setElsetRec(ElsetRec er) {
        this.rec = er;
    }

    public String getParseErrors() {
        return this.parseErrors;
    }

    public String getIntlID() {
        return this.intlid;
    }

    public void setIntlID(String id) {
        this.intlid = id;
    }

    public String getObjectID() {
        return this.objectID;
    }

    public void setObjectID(String id) {
        this.objectID = id;
    }

    public Date getEpoch() {
        return this.epoch;
    }

    public void setEpoch(Date d) {
        this.epoch = d;
    }

    public double getNDot() {
        return this.ndot;
    }

    public void setNDot(double val) {
        this.ndot = val;
    }

    public double getNDDot() {
        return this.nddot;
    }

    public void setNDDot(double val) {
        this.nddot = val;
    }

    public double getBstar() {
        return this.bstar;
    }

    public void setBstar(double val) {
        this.bstar = val;
    }

    public int getElNum() {
        return this.elnum;
    }

    public void setElNum(int num) {
        this.elnum = num;
    }

    public double getIncDeg() {
        return this.incDeg;
    }

    public void setIncDeg(double val) {
        this.incDeg = val;
    }

    public double getRaanDeg() {
        return this.raanDeg;
    }

    public void setRaanDeg(double val) {
        this.raanDeg = val;
    }

    public double getEcc() {
        return this.ecc;
    }

    public void setEcc(double val) {
        this.ecc = val;
    }

    public double getArgpDeg() {
        return this.argpDeg;
    }

    public void setArgpDeg(double val) {
        this.argpDeg = val;
    }

    public double getMaDeg() {
        return this.maDeg;
    }

    public void setMaDeg(double val) {
        this.maDeg = val;
    }

    public double getN() {
        return this.n;
    }

    public void setN(double val) {
        this.n = val;
    }

    public int getRevNum() {
        return this.revnum;
    }

    public void setRevNum(int val) {
        this.revnum = val;
    }

    public String getLine1() {
        return this.line1;
    }

    public String getLine2() {
        return this.line2;
    }

    public void parseLines(String line1, String line2) {
        this.parseErrors = null;
        this.rec = new ElsetRec();
        this.line1 = line1;
        this.line2 = line2;
        if (line1 == null || line1.trim().length() < 68) {
            this.addParseError("line1 too short");
        }
        if (line2 == null || line2.trim().length() < 68) {
            this.addParseError("line2 too short");
        }
        if (this.parseErrors != null) {
            return;
        }
        this.objectID = line1.substring(2, 7).trim();
        if (!this.objectID.equals(line2.substring(2, 7).trim())) {
            this.addParseError("ids don't match");
        }
        while (this.objectID.startsWith("0")) {
            this.objectID = this.objectID.substring(1);
        }
        this.rec.classification = line1.charAt(7);
        this.intlid = line1.substring(9, 17).trim();
        this.epoch = this.parseEpoch(line1.substring(18, 32).trim());
        this.ndot = this.gdi(line1.charAt(33), line1, 35, 44);
        this.nddot = this.gdi(line1.charAt(44), line1, 45, 50);
        this.nddot *= Math.pow(10.0, this.gd(line1, 50, 52));
        this.bstar = this.gdi(line1.charAt(53), line1, 54, 59);
        this.bstar *= Math.pow(10.0, this.gd(line1, 59, 61));
        this.elnum = (int)this.gd(line1, 64, 68);
        this.incDeg = this.gd(line2, 8, 16);
        this.raanDeg = this.gd(line2, 17, 25);
        this.ecc = this.gdi('+', line2, 26, 33);
        this.argpDeg = this.gd(line2, 34, 42);
        this.maDeg = this.gd(line2, 43, 51);
        this.n = this.gd(line2, 52, 63);
        this.revnum = (int)this.gd(line2, 63, 68);
        this.setValsToRec();
    }

    protected void setValsToRec() {
        double deg2rad = Math.PI / 180;
        double xpdotp = 229.1831180523293;
        this.rec.elnum = this.elnum;
        this.rec.revnum = this.revnum;
        this.rec.satID = this.objectID;
        this.rec.bstar = this.bstar;
        this.rec.inclo = this.incDeg * (Math.PI / 180);
        this.rec.nodeo = this.raanDeg * (Math.PI / 180);
        this.rec.argpo = this.argpDeg * (Math.PI / 180);
        this.rec.mo = this.maDeg * (Math.PI / 180);
        this.rec.ecco = this.ecc;
        this.rec.no_kozai = this.n / 229.1831180523293;
        this.rec.ndot = this.ndot / 330023.68999535416;
        this.rec.nddot = this.nddot / 4.7523411359331E8;
        SGP4.sgp4init('a', this.rec);
    }

    protected Date parseEpoch(String str) {
        int year;
        this.rec.epochyr = year = Integer.parseInt(str.substring(0, 2).trim());
        year = year > 56 ? (year += 1900) : (year += 2000);
        int doy = Integer.parseInt(str.substring(2, 5).trim());
        double dfrac = Double.parseDouble("0" + str.substring(5).trim());
        this.rec.epochdays = doy;
        this.rec.epochdays += dfrac;
        int hr = (int)(dfrac *= 24.0);
        dfrac = 60.0 * (dfrac - (double)hr);
        int mn = (int)dfrac;
        dfrac = 60.0 * (dfrac - (double)mn);
        int sc = (int)dfrac;
        dfrac = 1000.0 * (dfrac - (double)sc);
        int milli = (int)dfrac;
        GregorianCalendar gc = new GregorianCalendar(TimeZone.getTimeZone("UTC"));
        gc.clear();
        gc.set(1, year);
        gc.set(6, doy);
        gc.set(11, hr);
        gc.set(12, mn);
        gc.set(13, sc);
        gc.set(14, milli);
        double sec = (double)sc + dfrac / 1000.0;
        int mon = gc.get(2) + 1;
        int day = gc.get(5);
        double[] jd = SGP4.jday(year, mon, day, hr, mn, sec);
        this.rec.jdsatepoch = jd[0];
        this.rec.jdsatepochF = jd[1];
        return new Timestamp(gc.getTimeInMillis());
    }

    protected void addParseError(String err) {
        this.parseErrors = this.parseErrors == null || this.parseErrors.trim().length() == 0 ? err : this.parseErrors + "; " + err;
    }

    protected double gd(String str, int start, int end) {
        return this.gd(str, start, end, 0.0);
    }

    protected double gd(String str, int start, int end, double defVal) {
        double num = defVal;
        try {
            num = Double.parseDouble(str.substring(start, end).trim());
        }
        catch (Exception exception) {
            // empty catch block
        }
        return num;
    }

    protected double gdi(char sign, String str, int start, int end) {
        return this.gdi(sign, str, start, end, 0.0);
    }

    protected double gdi(char sign, String str, int start, int end, double defVal) {
        double num = defVal;
        try {
            num = Double.parseDouble("0." + str.substring(start, end).trim());
        }
        catch (Exception exception) {
            // empty catch block
        }
        if (sign == '-') {
            num *= -1.0;
        }
        return num;
    }
}

