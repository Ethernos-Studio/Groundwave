/*
 * Recovered by CFR decompilation from the corresponding HamRadio 3.1/3.2 JAR.
 * Treat as recovered source: do not change logic here without a golden
 * regression test and an upstream-source comparison.
 */
package dev.groundwave.orbit;


public class SGP4 {
    private static final double pi = Math.PI;
    private static final double twopi = Math.PI * 2;
    private static final double deg2rad = Math.PI / 180;
    public static final int wgs72old = 1;
    public static final int wgs72 = 2;
    public static final int wgs84 = 3;

    public static void dpper(double e3, double ee2, double peo, double pgho, double pho, double pinco, double plo, double se2, double se3, double sgh2, double sgh3, double sgh4, double sh2, double sh3, double si2, double si3, double sl2, double sl3, double sl4, double t, double xgh2, double xgh3, double xgh4, double xh2, double xh3, double xi2, double xi3, double xl2, double xl3, double xl4, double zmol, double zmos, char init, ElsetRec rec, char opsmode) {
        double zns = 1.19459E-5;
        double zes = 0.01675;
        double znl = 1.5835218E-4;
        double zel = 0.0549;
        double zm = zmos + zns * t;
        if (init == 'y') {
            zm = zmos;
        }
        double zf = zm + 2.0 * zes * Math.sin(zm);
        double sinzf = Math.sin(zf);
        double f2 = 0.5 * sinzf * sinzf - 0.25;
        double f3 = -0.5 * sinzf * Math.cos(zf);
        double ses = se2 * f2 + se3 * f3;
        double sis = si2 * f2 + si3 * f3;
        double sls = sl2 * f2 + sl3 * f3 + sl4 * sinzf;
        double sghs = sgh2 * f2 + sgh3 * f3 + sgh4 * sinzf;
        double shs = sh2 * f2 + sh3 * f3;
        zm = zmol + znl * t;
        if (init == 'y') {
            zm = zmol;
        }
        zf = zm + 2.0 * zel * Math.sin(zm);
        sinzf = Math.sin(zf);
        f2 = 0.5 * sinzf * sinzf - 0.25;
        f3 = -0.5 * sinzf * Math.cos(zf);
        double sel = ee2 * f2 + e3 * f3;
        double sil = xi2 * f2 + xi3 * f3;
        double sll = xl2 * f2 + xl3 * f3 + xl4 * sinzf;
        double sghl = xgh2 * f2 + xgh3 * f3 + xgh4 * sinzf;
        double shll = xh2 * f2 + xh3 * f3;
        double pe = ses + sel;
        double pinc = sis + sil;
        double pl = sls + sll;
        double pgh = sghs + sghl;
        double ph = shs + shll;
        if (init == 'n') {
            pl -= plo;
            pgh -= pgho;
            ph -= pho;
            rec.inclp += (pinc -= pinco);
            rec.ep += (pe -= peo);
            double sinip = Math.sin(rec.inclp);
            double cosip = Math.cos(rec.inclp);
            if (rec.inclp >= 0.2) {
                rec.argpp += (pgh -= cosip * (ph /= sinip));
                rec.nodep += ph;
                rec.mp += pl;
            } else {
                double sinop = Math.sin(rec.nodep);
                double cosop = Math.cos(rec.nodep);
                double alfdp = sinip * sinop;
                double betdp = sinip * cosop;
                double dalf = ph * cosop + pinc * cosip * sinop;
                double dbet = -ph * sinop + pinc * cosip * cosop;
                alfdp += dalf;
                betdp += dbet;
                rec.nodep = SGP4.fmod(rec.nodep, Math.PI * 2);
                if (rec.nodep < 0.0 && opsmode == 'a') {
                    rec.nodep += Math.PI * 2;
                }
                double xls = rec.mp + rec.argpp + cosip * rec.nodep;
                double dls = pl + pgh - pinc * rec.nodep * sinip;
                xls += dls;
                xls = SGP4.fmod(xls, Math.PI * 2);
                double xnoh = rec.nodep;
                rec.nodep = Math.atan2(alfdp, betdp);
                if (rec.nodep < 0.0 && opsmode == 'a') {
                    rec.nodep += Math.PI * 2;
                }
                if (Math.abs(xnoh - rec.nodep) > Math.PI) {
                    rec.nodep = rec.nodep < xnoh ? (rec.nodep += Math.PI * 2) : (rec.nodep -= Math.PI * 2);
                }
                rec.mp += pl;
                rec.argpp = xls - rec.mp - cosip * rec.nodep;
            }
        }
    }

    public static void dscom(double epoch, double ep, double argpp, double tc, double inclp, double nodep, double np, ElsetRec rec) {
        double zes = 0.01675;
        double zel = 0.0549;
        double c1ss = 2.9864797E-6;
        double c1l = 4.7968065E-7;
        double zsinis = 0.39785416;
        double zcosis = 0.91744867;
        double zcosgs = 0.1945905;
        double zsings = -0.98088458;
        rec.nm = np;
        rec.em = ep;
        rec.snodm = Math.sin(nodep);
        rec.cnodm = Math.cos(nodep);
        rec.sinomm = Math.sin(argpp);
        rec.cosomm = Math.cos(argpp);
        rec.sinim = Math.sin(inclp);
        rec.cosim = Math.cos(inclp);
        rec.emsq = rec.em * rec.em;
        double betasq = 1.0 - rec.emsq;
        rec.rtemsq = Math.sqrt(betasq);
        rec.peo = 0.0;
        rec.pinco = 0.0;
        rec.plo = 0.0;
        rec.pgho = 0.0;
        rec.pho = 0.0;
        rec.day = epoch + 18261.5 + tc / 1440.0;
        double xnodce = SGP4.fmod(4.523602 - 9.2422029E-4 * rec.day, Math.PI * 2);
        double stem = Math.sin(xnodce);
        double ctem = Math.cos(xnodce);
        double zcosil = 0.91375164 - 0.03568096 * ctem;
        double zsinil = Math.sqrt(1.0 - zcosil * zcosil);
        double zsinhl = 0.089683511 * stem / zsinil;
        double zcoshl = Math.sqrt(1.0 - zsinhl * zsinhl);
        rec.gam = 5.8351514 + 0.001944368 * rec.day;
        double zx = 0.39785416 * stem / zsinil;
        double zy = zcoshl * ctem + 0.91744867 * zsinhl * stem;
        zx = Math.atan2(zx, zy);
        zx = rec.gam + zx - xnodce;
        double zcosgl = Math.cos(zx);
        double zsingl = Math.sin(zx);
        double zcosg = 0.1945905;
        double zsing = -0.98088458;
        double zcosi = 0.91744867;
        double zsini = 0.39785416;
        double zcosh = rec.cnodm;
        double zsinh = rec.snodm;
        double cc = 2.9864797E-6;
        double xnoi = 1.0 / rec.nm;
        for (int lsflg = 1; lsflg <= 2; ++lsflg) {
            double a1 = zcosg * zcosh + zsing * zcosi * zsinh;
            double a3 = -zsing * zcosh + zcosg * zcosi * zsinh;
            double a7 = -zcosg * zsinh + zsing * zcosi * zcosh;
            double a8 = zsing * zsini;
            double a9 = zsing * zsinh + zcosg * zcosi * zcosh;
            double a10 = zcosg * zsini;
            double a2 = rec.cosim * a7 + rec.sinim * a8;
            double a4 = rec.cosim * a9 + rec.sinim * a10;
            double a5 = -rec.sinim * a7 + rec.cosim * a8;
            double a6 = -rec.sinim * a9 + rec.cosim * a10;
            double x1 = a1 * rec.cosomm + a2 * rec.sinomm;
            double x2 = a3 * rec.cosomm + a4 * rec.sinomm;
            double x3 = -a1 * rec.sinomm + a2 * rec.cosomm;
            double x4 = -a3 * rec.sinomm + a4 * rec.cosomm;
            double x5 = a5 * rec.sinomm;
            double x6 = a6 * rec.sinomm;
            double x7 = a5 * rec.cosomm;
            double x8 = a6 * rec.cosomm;
            rec.z31 = 12.0 * x1 * x1 - 3.0 * x3 * x3;
            rec.z32 = 24.0 * x1 * x2 - 6.0 * x3 * x4;
            rec.z33 = 12.0 * x2 * x2 - 3.0 * x4 * x4;
            rec.z1 = 3.0 * (a1 * a1 + a2 * a2) + rec.z31 * rec.emsq;
            rec.z2 = 6.0 * (a1 * a3 + a2 * a4) + rec.z32 * rec.emsq;
            rec.z3 = 3.0 * (a3 * a3 + a4 * a4) + rec.z33 * rec.emsq;
            rec.z11 = -6.0 * a1 * a5 + rec.emsq * (-24.0 * x1 * x7 - 6.0 * x3 * x5);
            rec.z12 = -6.0 * (a1 * a6 + a3 * a5) + rec.emsq * (-24.0 * (x2 * x7 + x1 * x8) - 6.0 * (x3 * x6 + x4 * x5));
            rec.z13 = -6.0 * a3 * a6 + rec.emsq * (-24.0 * x2 * x8 - 6.0 * x4 * x6);
            rec.z21 = 6.0 * a2 * a5 + rec.emsq * (24.0 * x1 * x5 - 6.0 * x3 * x7);
            rec.z22 = 6.0 * (a4 * a5 + a2 * a6) + rec.emsq * (24.0 * (x2 * x5 + x1 * x6) - 6.0 * (x4 * x7 + x3 * x8));
            rec.z23 = 6.0 * a4 * a6 + rec.emsq * (24.0 * x2 * x6 - 6.0 * x4 * x8);
            rec.z1 = rec.z1 + rec.z1 + betasq * rec.z31;
            rec.z2 = rec.z2 + rec.z2 + betasq * rec.z32;
            rec.z3 = rec.z3 + rec.z3 + betasq * rec.z33;
            rec.s3 = cc * xnoi;
            rec.s2 = -0.5 * rec.s3 / rec.rtemsq;
            rec.s4 = rec.s3 * rec.rtemsq;
            rec.s1 = -15.0 * rec.em * rec.s4;
            rec.s5 = x1 * x3 + x2 * x4;
            rec.s6 = x2 * x3 + x1 * x4;
            rec.s7 = x2 * x4 - x1 * x3;
            if (lsflg != 1) continue;
            rec.ss1 = rec.s1;
            rec.ss2 = rec.s2;
            rec.ss3 = rec.s3;
            rec.ss4 = rec.s4;
            rec.ss5 = rec.s5;
            rec.ss6 = rec.s6;
            rec.ss7 = rec.s7;
            rec.sz1 = rec.z1;
            rec.sz2 = rec.z2;
            rec.sz3 = rec.z3;
            rec.sz11 = rec.z11;
            rec.sz12 = rec.z12;
            rec.sz13 = rec.z13;
            rec.sz21 = rec.z21;
            rec.sz22 = rec.z22;
            rec.sz23 = rec.z23;
            rec.sz31 = rec.z31;
            rec.sz32 = rec.z32;
            rec.sz33 = rec.z33;
            zcosg = zcosgl;
            zsing = zsingl;
            zcosi = zcosil;
            zsini = zsinil;
            zcosh = zcoshl * rec.cnodm + zsinhl * rec.snodm;
            zsinh = rec.snodm * zcoshl - rec.cnodm * zsinhl;
            cc = 4.7968065E-7;
        }
        rec.zmol = SGP4.fmod(4.7199672 + 0.2299715 * rec.day - rec.gam, Math.PI * 2);
        rec.zmos = SGP4.fmod(6.2565837 + 0.017201977 * rec.day, Math.PI * 2);
        rec.se2 = 2.0 * rec.ss1 * rec.ss6;
        rec.se3 = 2.0 * rec.ss1 * rec.ss7;
        rec.si2 = 2.0 * rec.ss2 * rec.sz12;
        rec.si3 = 2.0 * rec.ss2 * (rec.sz13 - rec.sz11);
        rec.sl2 = -2.0 * rec.ss3 * rec.sz2;
        rec.sl3 = -2.0 * rec.ss3 * (rec.sz3 - rec.sz1);
        rec.sl4 = -2.0 * rec.ss3 * (-21.0 - 9.0 * rec.emsq) * 0.01675;
        rec.sgh2 = 2.0 * rec.ss4 * rec.sz32;
        rec.sgh3 = 2.0 * rec.ss4 * (rec.sz33 - rec.sz31);
        rec.sgh4 = -18.0 * rec.ss4 * 0.01675;
        rec.sh2 = -2.0 * rec.ss2 * rec.sz22;
        rec.sh3 = -2.0 * rec.ss2 * (rec.sz23 - rec.sz21);
        rec.ee2 = 2.0 * rec.s1 * rec.s6;
        rec.e3 = 2.0 * rec.s1 * rec.s7;
        rec.xi2 = 2.0 * rec.s2 * rec.z12;
        rec.xi3 = 2.0 * rec.s2 * (rec.z13 - rec.z11);
        rec.xl2 = -2.0 * rec.s3 * rec.z2;
        rec.xl3 = -2.0 * rec.s3 * (rec.z3 - rec.z1);
        rec.xl4 = -2.0 * rec.s3 * (-21.0 - 9.0 * rec.emsq) * 0.0549;
        rec.xgh2 = 2.0 * rec.s4 * rec.z32;
        rec.xgh3 = 2.0 * rec.s4 * (rec.z33 - rec.z31);
        rec.xgh4 = -18.0 * rec.s4 * 0.0549;
        rec.xh2 = -2.0 * rec.s2 * rec.z22;
        rec.xh3 = -2.0 * rec.s2 * (rec.z23 - rec.z21);
    }

    public static void dsinit(double tc, double xpidot, ElsetRec rec) {
        double aonv = 0.0;
        double q22 = 1.7891679E-6;
        double q31 = 2.1460748E-6;
        double q33 = 2.2123015E-7;
        double root22 = 1.7891679E-6;
        double root44 = 7.3636953E-9;
        double root54 = 2.1765803E-9;
        double rptim = 0.0043752690880113;
        double root32 = 3.7393792E-7;
        double root52 = 1.1428639E-7;
        double x2o3 = 0.6666666666666666;
        double znl = 1.5835218E-4;
        double zns = 1.19459E-5;
        rec.irez = 0;
        if (rec.nm < 0.0052359877 && rec.nm > 0.0034906585) {
            rec.irez = 1;
        }
        if (rec.nm >= 0.00826 && rec.nm <= 0.00924 && rec.em >= 0.5) {
            rec.irez = 2;
        }
        double ses = rec.ss1 * zns * rec.ss5;
        double sis = rec.ss2 * zns * (rec.sz11 + rec.sz13);
        double sls = -zns * rec.ss3 * (rec.sz1 + rec.sz3 - 14.0 - 6.0 * rec.emsq);
        double sghs = rec.ss4 * zns * (rec.sz31 + rec.sz33 - 6.0);
        double shs = -zns * rec.ss2 * (rec.sz21 + rec.sz23);
        if (rec.inclm < 0.052359877 || rec.inclm > 3.0892327765897933) {
            shs = 0.0;
        }
        if (rec.sinim != 0.0) {
            shs /= rec.sinim;
        }
        double sgs = sghs - rec.cosim * shs;
        rec.dedt = ses + rec.s1 * znl * rec.s5;
        rec.didt = sis + rec.s2 * znl * (rec.z11 + rec.z13);
        rec.dmdt = sls - znl * rec.s3 * (rec.z1 + rec.z3 - 14.0 - 6.0 * rec.emsq);
        double sghl = rec.s4 * znl * (rec.z31 + rec.z33 - 6.0);
        double shll = -znl * rec.s2 * (rec.z21 + rec.z23);
        if (rec.inclm < 0.052359877 || rec.inclm > 3.0892327765897933) {
            shll = 0.0;
        }
        rec.domdt = sgs + sghl;
        rec.dnodt = shs;
        if (rec.sinim != 0.0) {
            rec.domdt -= rec.cosim / rec.sinim * shll;
            rec.dnodt += shll / rec.sinim;
        }
        rec.dndt = 0.0;
        double theta = SGP4.fmod(rec.gsto + tc * rptim, Math.PI * 2);
        rec.em += rec.dedt * rec.t;
        rec.inclm += rec.didt * rec.t;
        rec.argpm += rec.domdt * rec.t;
        rec.nodem += rec.dnodt * rec.t;
        rec.mm += rec.dmdt * rec.t;
        if (rec.irez != 0) {
            double f220;
            double g310;
            aonv = Math.pow(rec.nm / rec.xke, x2o3);
            if (rec.irez == 2) {
                double g532;
                double g521;
                double g533;
                double g520;
                double g422;
                double g410;
                double g322;
                double g211;
                double cosisq = rec.cosim * rec.cosim;
                double emo = rec.em;
                rec.em = rec.ecco;
                double emsqo = rec.emsq;
                rec.emsq = rec.eccsq;
                double eoc = rec.em * rec.emsq;
                double g201 = -0.306 - (rec.em - 0.64) * 0.44;
                if (rec.em <= 0.65) {
                    g211 = 3.616 - 13.247 * rec.em + 16.29 * rec.emsq;
                    g310 = -19.302 + 117.39 * rec.em - 228.419 * rec.emsq + 156.591 * eoc;
                    g322 = -18.9068 + 109.7927 * rec.em - 214.6334 * rec.emsq + 146.5816 * eoc;
                    g410 = -41.122 + 242.694 * rec.em - 471.094 * rec.emsq + 313.953 * eoc;
                    g422 = -146.407 + 841.88 * rec.em - 1629.014 * rec.emsq + 1083.435 * eoc;
                    g520 = -532.114 + 3017.977 * rec.em - 5740.032 * rec.emsq + 3708.276 * eoc;
                } else {
                    g211 = -72.099 + 331.819 * rec.em - 508.738 * rec.emsq + 266.724 * eoc;
                    g310 = -346.844 + 1582.851 * rec.em - 2415.925 * rec.emsq + 1246.113 * eoc;
                    g322 = -342.585 + 1554.908 * rec.em - 2366.899 * rec.emsq + 1215.972 * eoc;
                    g410 = -1052.797 + 4758.686 * rec.em - 7193.992 * rec.emsq + 3651.957 * eoc;
                    g422 = -3581.69 + 16178.11 * rec.em - 24462.77 * rec.emsq + 12422.52 * eoc;
                    g520 = rec.em > 0.715 ? -5149.66 + 29936.92 * rec.em - 54087.36 * rec.emsq + 31324.56 * eoc : 1464.74 - 4664.75 * rec.em + 3763.64 * rec.emsq;
                }
                if (rec.em < 0.7) {
                    g533 = -919.2277 + 4988.61 * rec.em - 9064.77 * rec.emsq + 5542.21 * eoc;
                    g521 = -822.71072 + 4568.6173 * rec.em - 8491.4146 * rec.emsq + 5337.524 * eoc;
                    g532 = -853.666 + 4690.25 * rec.em - 8624.77 * rec.emsq + 5341.4 * eoc;
                } else {
                    g533 = -37995.78 + 161616.52 * rec.em - 229838.2 * rec.emsq + 109377.94 * eoc;
                    g521 = -51752.104 + 218913.95 * rec.em - 309468.16 * rec.emsq + 146349.42 * eoc;
                    g532 = -40023.88 + 170470.89 * rec.em - 242699.48 * rec.emsq + 115605.82 * eoc;
                }
                double sini2 = rec.sinim * rec.sinim;
                f220 = 0.75 * (1.0 + 2.0 * rec.cosim + cosisq);
                double f221 = 1.5 * sini2;
                double f321 = 1.875 * rec.sinim * (1.0 - 2.0 * rec.cosim - 3.0 * cosisq);
                double f322 = -1.875 * rec.sinim * (1.0 + 2.0 * rec.cosim - 3.0 * cosisq);
                double f441 = 35.0 * sini2 * f220;
                double f442 = 39.375 * sini2 * sini2;
                double f522 = 9.84375 * rec.sinim * (sini2 * (1.0 - 2.0 * rec.cosim - 5.0 * cosisq) + 0.33333333 * (-2.0 + 4.0 * rec.cosim + 6.0 * cosisq));
                double f523 = rec.sinim * (4.92187512 * sini2 * (-2.0 - 4.0 * rec.cosim + 10.0 * cosisq) + 6.56250012 * (1.0 + 2.0 * rec.cosim - 3.0 * cosisq));
                double f542 = 29.53125 * rec.sinim * (2.0 - 8.0 * rec.cosim + cosisq * (-12.0 + 8.0 * rec.cosim + 10.0 * cosisq));
                double f543 = 29.53125 * rec.sinim * (-2.0 - 8.0 * rec.cosim + cosisq * (12.0 + 8.0 * rec.cosim - 10.0 * cosisq));
                double xno2 = rec.nm * rec.nm;
                double ainv2 = aonv * aonv;
                double temp1 = 3.0 * xno2 * ainv2;
                double temp = temp1 * root22;
                rec.d2201 = temp * f220 * g201;
                rec.d2211 = temp * f221 * g211;
                temp = (temp1 *= aonv) * root32;
                rec.d3210 = temp * f321 * g310;
                rec.d3222 = temp * f322 * g322;
                temp = 2.0 * (temp1 *= aonv) * root44;
                rec.d4410 = temp * f441 * g410;
                rec.d4422 = temp * f442 * g422;
                temp = (temp1 *= aonv) * root52;
                rec.d5220 = temp * f522 * g520;
                rec.d5232 = temp * f523 * g532;
                temp = 2.0 * temp1 * root54;
                rec.d5421 = temp * f542 * g521;
                rec.d5433 = temp * f543 * g533;
                rec.xlamo = SGP4.fmod(rec.mo + rec.nodeo + rec.nodeo - theta - theta, Math.PI * 2);
                rec.xfact = rec.mdot + rec.dmdt + 2.0 * (rec.nodedot + rec.dnodt - rptim) - rec.no_unkozai;
                rec.em = emo;
                rec.emsq = emsqo;
            }
            if (rec.irez == 1) {
                double g200 = 1.0 + rec.emsq * (-2.5 + 0.8125 * rec.emsq);
                g310 = 1.0 + 2.0 * rec.emsq;
                double g300 = 1.0 + rec.emsq * (-6.0 + 6.60937 * rec.emsq);
                f220 = 0.75 * (1.0 + rec.cosim) * (1.0 + rec.cosim);
                double f311 = 0.9375 * rec.sinim * rec.sinim * (1.0 + 3.0 * rec.cosim) - 0.75 * (1.0 + rec.cosim);
                double f330 = 1.0 + rec.cosim;
                f330 = 1.875 * f330 * f330 * f330;
                rec.del1 = 3.0 * rec.nm * rec.nm * aonv * aonv;
                rec.del2 = 2.0 * rec.del1 * f220 * g200 * q22;
                rec.del3 = 3.0 * rec.del1 * f330 * g300 * q33 * aonv;
                rec.del1 = rec.del1 * f311 * g310 * q31 * aonv;
                rec.xlamo = SGP4.fmod(rec.mo + rec.nodeo + rec.argpo - theta, Math.PI * 2);
                rec.xfact = rec.mdot + xpidot - rptim + rec.dmdt + rec.domdt + rec.dnodt - rec.no_unkozai;
            }
            rec.xli = rec.xlamo;
            rec.xni = rec.no_unkozai;
            rec.atime = 0.0;
            rec.nm = rec.no_unkozai + rec.dndt;
        }
    }

    public static void dspace(double tc, ElsetRec rec) {
        double xndt = 0.0;
        double xnddt = 0.0;
        double xldot = 0.0;
        double fasx2 = 0.13130908;
        double fasx4 = 2.8843198;
        double fasx6 = 0.37448087;
        double g22 = 5.7686396;
        double g32 = 0.95240898;
        double g44 = 1.8014998;
        double g52 = 1.050833;
        double g54 = 4.4108898;
        double rptim = 0.0043752690880113;
        double stepp = 720.0;
        double stepn = -720.0;
        double step2 = 259200.0;
        rec.dndt = 0.0;
        double theta = SGP4.fmod(rec.gsto + tc * rptim, Math.PI * 2);
        rec.em += rec.dedt * rec.t;
        rec.inclm += rec.didt * rec.t;
        rec.argpm += rec.domdt * rec.t;
        rec.nodem += rec.dnodt * rec.t;
        rec.mm += rec.dmdt * rec.t;
        double ft = 0.0;
        if (rec.irez != 0) {
            if (rec.atime == 0.0 || rec.t * rec.atime <= 0.0 || Math.abs(rec.t) < Math.abs(rec.atime)) {
                rec.atime = 0.0;
                rec.xni = rec.no_unkozai;
                rec.xli = rec.xlamo;
            }
            double delt = rec.t > 0.0 ? stepp : stepn;
            int iretn = 381;
            while (iretn == 381) {
                if (rec.irez != 2) {
                    xndt = rec.del1 * Math.sin(rec.xli - fasx2) + rec.del2 * Math.sin(2.0 * (rec.xli - fasx4)) + rec.del3 * Math.sin(3.0 * (rec.xli - fasx6));
                    xldot = rec.xni + rec.xfact;
                    xnddt = rec.del1 * Math.cos(rec.xli - fasx2) + 2.0 * rec.del2 * Math.cos(2.0 * (rec.xli - fasx4)) + 3.0 * rec.del3 * Math.cos(3.0 * (rec.xli - fasx6));
                    xnddt *= xldot;
                } else {
                    double xomi = rec.argpo + rec.argpdot * rec.atime;
                    double x2omi = xomi + xomi;
                    double x2li = rec.xli + rec.xli;
                    xndt = rec.d2201 * Math.sin(x2omi + rec.xli - g22) + rec.d2211 * Math.sin(rec.xli - g22) + rec.d3210 * Math.sin(xomi + rec.xli - g32) + rec.d3222 * Math.sin(-xomi + rec.xli - g32) + rec.d4410 * Math.sin(x2omi + x2li - g44) + rec.d4422 * Math.sin(x2li - g44) + rec.d5220 * Math.sin(xomi + rec.xli - g52) + rec.d5232 * Math.sin(-xomi + rec.xli - g52) + rec.d5421 * Math.sin(xomi + x2li - g54) + rec.d5433 * Math.sin(-xomi + x2li - g54);
                    xldot = rec.xni + rec.xfact;
                    xnddt = rec.d2201 * Math.cos(x2omi + rec.xli - g22) + rec.d2211 * Math.cos(rec.xli - g22) + rec.d3210 * Math.cos(xomi + rec.xli - g32) + rec.d3222 * Math.cos(-xomi + rec.xli - g32) + rec.d5220 * Math.cos(xomi + rec.xli - g52) + rec.d5232 * Math.cos(-xomi + rec.xli - g52) + 2.0 * (rec.d4410 * Math.cos(x2omi + x2li - g44) + rec.d4422 * Math.cos(x2li - g44) + rec.d5421 * Math.cos(xomi + x2li - g54) + rec.d5433 * Math.cos(-xomi + x2li - g54));
                    xnddt *= xldot;
                }
                if (Math.abs(rec.t - rec.atime) >= stepp) {
                    iretn = 381;
                } else {
                    ft = rec.t - rec.atime;
                    iretn = 0;
                }
                if (iretn != 381) continue;
                rec.xli = rec.xli + xldot * delt + xndt * step2;
                rec.xni = rec.xni + xndt * delt + xnddt * step2;
                rec.atime += delt;
            }
            rec.nm = rec.xni + xndt * ft + xnddt * ft * ft * 0.5;
            double xl = rec.xli + xldot * ft + xndt * ft * ft * 0.5;
            if (rec.irez != 1) {
                rec.mm = xl - 2.0 * rec.nodem + 2.0 * theta;
                rec.dndt = rec.nm - rec.no_unkozai;
            } else {
                rec.mm = xl - rec.nodem - rec.argpm + theta;
                rec.dndt = rec.nm - rec.no_unkozai;
            }
            rec.nm = rec.no_unkozai + rec.dndt;
        }
    }

    public static void initl(double epoch, ElsetRec rec) {
        double fk5r;
        double tfrac;
        double c1p2p;
        double x2o3 = 0.6666666666666666;
        rec.eccsq = rec.ecco * rec.ecco;
        rec.omeosq = 1.0 - rec.eccsq;
        rec.rteosq = Math.sqrt(rec.omeosq);
        rec.cosio = Math.cos(rec.inclo);
        rec.cosio2 = rec.cosio * rec.cosio;
        double ak = Math.pow(rec.xke / rec.no_kozai, x2o3);
        double d1 = 0.75 * rec.j2 * (3.0 * rec.cosio2 - 1.0) / (rec.rteosq * rec.omeosq);
        double del = d1 / (ak * ak);
        double adel = ak * (1.0 - del * del - del * (0.3333333333333333 + 134.0 * del * del / 81.0));
        del = d1 / (adel * adel);
        rec.no_unkozai = rec.no_kozai / (1.0 + del);
        rec.ao = Math.pow(rec.xke / rec.no_unkozai, x2o3);
        rec.sinio = Math.sin(rec.inclo);
        double po = rec.ao * rec.omeosq;
        rec.con42 = 1.0 - 5.0 * rec.cosio2;
        rec.con41 = -rec.con42 - rec.cosio2 - rec.cosio2;
        rec.ainv = 1.0 / rec.ao;
        rec.posq = po * po;
        rec.rp = rec.ao * (1.0 - rec.ecco);
        rec.method = (char)110;
        double thgr70 = 1.7321343856509375;
        double c1 = 0.017202791694070362;
        double ts70 = epoch - 7305.0;
        double ds70 = Math.floor(ts70 + 1.0E-8);
        double gsto1 = SGP4.fmod(thgr70 + c1 * ds70 + (c1p2p = c1 + Math.PI * 2) * (tfrac = ts70 - ds70) + ts70 * ts70 * (fk5r = 5.075514194322695E-15), Math.PI * 2);
        if (gsto1 < 0.0) {
            gsto1 += Math.PI * 2;
        }
        rec.gsto = SGP4.gstime(epoch + 2433281.5);
    }

    public static boolean sgp4init(char opsmode, ElsetRec satrec) {
        double epoch = satrec.jdsatepoch + satrec.jdsatepochF - 2433281.5;
        double temp4 = 1.5E-12;
        satrec.isimp = 0;
        satrec.method = (char)110;
        satrec.aycof = 0.0;
        satrec.con41 = 0.0;
        satrec.cc1 = 0.0;
        satrec.cc4 = 0.0;
        satrec.cc5 = 0.0;
        satrec.d2 = 0.0;
        satrec.d3 = 0.0;
        satrec.d4 = 0.0;
        satrec.delmo = 0.0;
        satrec.eta = 0.0;
        satrec.argpdot = 0.0;
        satrec.omgcof = 0.0;
        satrec.sinmao = 0.0;
        satrec.t = 0.0;
        satrec.t2cof = 0.0;
        satrec.t3cof = 0.0;
        satrec.t4cof = 0.0;
        satrec.t5cof = 0.0;
        satrec.x1mth2 = 0.0;
        satrec.x7thm1 = 0.0;
        satrec.mdot = 0.0;
        satrec.nodedot = 0.0;
        satrec.xlcof = 0.0;
        satrec.xmcof = 0.0;
        satrec.nodecf = 0.0;
        satrec.irez = 0;
        satrec.d2201 = 0.0;
        satrec.d2211 = 0.0;
        satrec.d3210 = 0.0;
        satrec.d3222 = 0.0;
        satrec.d4410 = 0.0;
        satrec.d4422 = 0.0;
        satrec.d5220 = 0.0;
        satrec.d5232 = 0.0;
        satrec.d5421 = 0.0;
        satrec.d5433 = 0.0;
        satrec.dedt = 0.0;
        satrec.del1 = 0.0;
        satrec.del2 = 0.0;
        satrec.del3 = 0.0;
        satrec.didt = 0.0;
        satrec.dmdt = 0.0;
        satrec.dnodt = 0.0;
        satrec.domdt = 0.0;
        satrec.e3 = 0.0;
        satrec.ee2 = 0.0;
        satrec.peo = 0.0;
        satrec.pgho = 0.0;
        satrec.pho = 0.0;
        satrec.pinco = 0.0;
        satrec.plo = 0.0;
        satrec.se2 = 0.0;
        satrec.se3 = 0.0;
        satrec.sgh2 = 0.0;
        satrec.sgh3 = 0.0;
        satrec.sgh4 = 0.0;
        satrec.sh2 = 0.0;
        satrec.sh3 = 0.0;
        satrec.si2 = 0.0;
        satrec.si3 = 0.0;
        satrec.sl2 = 0.0;
        satrec.sl3 = 0.0;
        satrec.sl4 = 0.0;
        satrec.gsto = 0.0;
        satrec.xfact = 0.0;
        satrec.xgh2 = 0.0;
        satrec.xgh3 = 0.0;
        satrec.xgh4 = 0.0;
        satrec.xh2 = 0.0;
        satrec.xh3 = 0.0;
        satrec.xi2 = 0.0;
        satrec.xi3 = 0.0;
        satrec.xl2 = 0.0;
        satrec.xl3 = 0.0;
        satrec.xl4 = 0.0;
        satrec.xlamo = 0.0;
        satrec.zmol = 0.0;
        satrec.zmos = 0.0;
        satrec.atime = 0.0;
        satrec.xli = 0.0;
        satrec.xni = 0.0;
        SGP4.getgravconst(satrec.whichconst, satrec);
        satrec.error = 0;
        satrec.operationmode = opsmode;
        satrec.nm = 0.0;
        satrec.mm = 0.0;
        satrec.Om = 0.0;
        satrec.im = 0.0;
        satrec.em = 0.0;
        satrec.am = 0.0;
        double ss = 78.0 / satrec.radiusearthkm + 1.0;
        double qzms2ttemp = 42.0 / satrec.radiusearthkm;
        double qzms2t = qzms2ttemp * qzms2ttemp * qzms2ttemp * qzms2ttemp;
        double x2o3 = 0.6666666666666666;
        satrec.init = (char)121;
        satrec.t = 0.0;
        SGP4.initl(epoch, satrec);
        satrec.a = Math.pow(satrec.no_unkozai * satrec.tumin, -0.6666666666666666);
        satrec.alta = satrec.a * (1.0 + satrec.ecco) - 1.0;
        satrec.altp = satrec.a * (1.0 - satrec.ecco) - 1.0;
        satrec.error = 0;
        if (satrec.omeosq >= 0.0 || satrec.no_unkozai >= 0.0) {
            satrec.isimp = 0;
            if (satrec.rp < 220.0 / satrec.radiusearthkm + 1.0) {
                satrec.isimp = 1;
            }
            double sfour = ss;
            double qzms24 = qzms2t;
            double perige = (satrec.rp - 1.0) * satrec.radiusearthkm;
            if (perige < 156.0) {
                sfour = perige - 78.0;
                if (perige < 98.0) {
                    sfour = 20.0;
                }
                double qzms24temp = (120.0 - sfour) / satrec.radiusearthkm;
                qzms24 = qzms24temp * qzms24temp * qzms24temp * qzms24temp;
                sfour = sfour / satrec.radiusearthkm + 1.0;
            }
            double pinvsq = 1.0 / satrec.posq;
            double tsi = 1.0 / (satrec.ao - sfour);
            satrec.eta = satrec.ao * satrec.ecco * tsi;
            double etasq = satrec.eta * satrec.eta;
            double eeta = satrec.ecco * satrec.eta;
            double psisq = Math.abs(1.0 - etasq);
            double coef = qzms24 * Math.pow(tsi, 4.0);
            double coef1 = coef / Math.pow(psisq, 3.5);
            double cc2 = coef1 * satrec.no_unkozai * (satrec.ao * (1.0 + 1.5 * etasq + eeta * (4.0 + etasq)) + 0.375 * satrec.j2 * tsi / psisq * satrec.con41 * (8.0 + 3.0 * etasq * (8.0 + etasq)));
            satrec.cc1 = satrec.bstar * cc2;
            double cc3 = 0.0;
            if (satrec.ecco > 1.0E-4) {
                cc3 = -2.0 * coef * tsi * satrec.j3oj2 * satrec.no_unkozai * satrec.sinio / satrec.ecco;
            }
            satrec.x1mth2 = 1.0 - satrec.cosio2;
            satrec.cc4 = 2.0 * satrec.no_unkozai * coef1 * satrec.ao * satrec.omeosq * (satrec.eta * (2.0 + 0.5 * etasq) + satrec.ecco * (0.5 + 2.0 * etasq) - satrec.j2 * tsi / (satrec.ao * psisq) * (-3.0 * satrec.con41 * (1.0 - 2.0 * eeta + etasq * (1.5 - 0.5 * eeta)) + 0.75 * satrec.x1mth2 * (2.0 * etasq - eeta * (1.0 + etasq)) * Math.cos(2.0 * satrec.argpo)));
            satrec.cc5 = 2.0 * coef1 * satrec.ao * satrec.omeosq * (1.0 + 2.75 * (etasq + eeta) + eeta * etasq);
            double cosio4 = satrec.cosio2 * satrec.cosio2;
            double temp1 = 1.5 * satrec.j2 * pinvsq * satrec.no_unkozai;
            double temp2 = 0.5 * temp1 * satrec.j2 * pinvsq;
            double temp3 = -0.46875 * satrec.j4 * pinvsq * pinvsq * satrec.no_unkozai;
            satrec.mdot = satrec.no_unkozai + 0.5 * temp1 * satrec.rteosq * satrec.con41 + 0.0625 * temp2 * satrec.rteosq * (13.0 - 78.0 * satrec.cosio2 + 137.0 * cosio4);
            satrec.argpdot = -0.5 * temp1 * satrec.con42 + 0.0625 * temp2 * (7.0 - 114.0 * satrec.cosio2 + 395.0 * cosio4) + temp3 * (3.0 - 36.0 * satrec.cosio2 + 49.0 * cosio4);
            double xhdot1 = -temp1 * satrec.cosio;
            satrec.nodedot = xhdot1 + (0.5 * temp2 * (4.0 - 19.0 * satrec.cosio2) + 2.0 * temp3 * (3.0 - 7.0 * satrec.cosio2)) * satrec.cosio;
            double xpidot = satrec.argpdot + satrec.nodedot;
            satrec.omgcof = satrec.bstar * cc3 * Math.cos(satrec.argpo);
            satrec.xmcof = 0.0;
            if (satrec.ecco > 1.0E-4) {
                satrec.xmcof = -x2o3 * coef * satrec.bstar / eeta;
            }
            satrec.nodecf = 3.5 * satrec.omeosq * xhdot1 * satrec.cc1;
            satrec.t2cof = 1.5 * satrec.cc1;
            satrec.xlcof = Math.abs(satrec.cosio + 1.0) > 1.5E-12 ? -0.25 * satrec.j3oj2 * satrec.sinio * (3.0 + 5.0 * satrec.cosio) / (1.0 + satrec.cosio) : -0.25 * satrec.j3oj2 * satrec.sinio * (3.0 + 5.0 * satrec.cosio) / 1.5E-12;
            satrec.aycof = -0.5 * satrec.j3oj2 * satrec.sinio;
            double delmotemp = 1.0 + satrec.eta * Math.cos(satrec.mo);
            satrec.delmo = delmotemp * delmotemp * delmotemp;
            satrec.sinmao = Math.sin(satrec.mo);
            satrec.x7thm1 = 7.0 * satrec.cosio2 - 1.0;
            if (Math.PI * 2 / satrec.no_unkozai >= 225.0) {
                satrec.method = (char)100;
                satrec.isimp = 1;
                double tc = 0.0;
                satrec.inclm = satrec.inclo;
                SGP4.dscom(epoch, satrec.ecco, satrec.argpo, tc, satrec.inclo, satrec.nodeo, satrec.no_unkozai, satrec);
                satrec.ep = satrec.ecco;
                satrec.inclp = satrec.inclo;
                satrec.nodep = satrec.nodeo;
                satrec.argpp = satrec.argpo;
                satrec.mp = satrec.mo;
                SGP4.dpper(satrec.e3, satrec.ee2, satrec.peo, satrec.pgho, satrec.pho, satrec.pinco, satrec.plo, satrec.se2, satrec.se3, satrec.sgh2, satrec.sgh3, satrec.sgh4, satrec.sh2, satrec.sh3, satrec.si2, satrec.si3, satrec.sl2, satrec.sl3, satrec.sl4, satrec.t, satrec.xgh2, satrec.xgh3, satrec.xgh4, satrec.xh2, satrec.xh3, satrec.xi2, satrec.xi3, satrec.xl2, satrec.xl3, satrec.xl4, satrec.zmol, satrec.zmos, satrec.init, satrec, satrec.operationmode);
                satrec.ecco = satrec.ep;
                satrec.inclo = satrec.inclp;
                satrec.nodeo = satrec.nodep;
                satrec.argpo = satrec.argpp;
                satrec.mo = satrec.mp;
                satrec.argpm = 0.0;
                satrec.nodem = 0.0;
                satrec.mm = 0.0;
                SGP4.dsinit(tc, xpidot, satrec);
            }
            if (satrec.isimp != 1) {
                double cc1sq = satrec.cc1 * satrec.cc1;
                satrec.d2 = 4.0 * satrec.ao * tsi * cc1sq;
                double temp = satrec.d2 * tsi * satrec.cc1 / 3.0;
                satrec.d3 = (17.0 * satrec.ao + sfour) * temp;
                satrec.d4 = 0.5 * temp * satrec.ao * tsi * (221.0 * satrec.ao + 31.0 * sfour) * satrec.cc1;
                satrec.t3cof = satrec.d2 + 2.0 * cc1sq;
                satrec.t4cof = 0.25 * (3.0 * satrec.d3 + satrec.cc1 * (12.0 * satrec.d2 + 10.0 * cc1sq));
                satrec.t5cof = 0.2 * (3.0 * satrec.d4 + 12.0 * satrec.cc1 * satrec.d3 + 6.0 * satrec.d2 * satrec.d2 + 15.0 * cc1sq * (2.0 * satrec.d2 + cc1sq));
            }
        }
        double[] r = new double[3];
        double[] v = new double[3];
        SGP4.sgp4(satrec, 0.0, r, v);
        satrec.init = (char)110;
        return true;
    }

    public static boolean sgp4(ElsetRec satrec, double tsince, double[] r, double[] v) {
        double u;
        double mrt = 0.0;
        double temp4 = 1.5E-12;
        double x2o3 = 0.6666666666666666;
        double vkmpersec = satrec.radiusearthkm * satrec.xke / 60.0;
        satrec.t = tsince;
        satrec.error = 0;
        double xmdf = satrec.mo + satrec.mdot * satrec.t;
        double argpdf = satrec.argpo + satrec.argpdot * satrec.t;
        double nodedf = satrec.nodeo + satrec.nodedot * satrec.t;
        satrec.argpm = argpdf;
        satrec.mm = xmdf;
        double t2 = satrec.t * satrec.t;
        satrec.nodem = nodedf + satrec.nodecf * t2;
        double tempa = 1.0 - satrec.cc1 * satrec.t;
        double tempe = satrec.bstar * satrec.cc4 * satrec.t;
        double templ = satrec.t2cof * t2;
        double delomg = 0.0;
        double delmtemp = 0.0;
        double delm = 0.0;
        double temp = 0.0;
        double t3 = 0.0;
        double t4 = 0.0;
        mrt = 0.0;
        if (satrec.isimp != 1) {
            delomg = satrec.omgcof * satrec.t;
            delmtemp = 1.0 + satrec.eta * Math.cos(xmdf);
            delm = satrec.xmcof * (delmtemp * delmtemp * delmtemp - satrec.delmo);
            temp = delomg + delm;
            satrec.mm = xmdf + temp;
            satrec.argpm = argpdf - temp;
            t3 = t2 * satrec.t;
            t4 = t3 * satrec.t;
            tempa = tempa - satrec.d2 * t2 - satrec.d3 * t3 - satrec.d4 * t4;
            tempe += satrec.bstar * satrec.cc5 * (Math.sin(satrec.mm) - satrec.sinmao);
            templ = templ + satrec.t3cof * t3 + t4 * (satrec.t4cof + satrec.t * satrec.t5cof);
        }
        double tc = 0.0;
        satrec.nm = satrec.no_unkozai;
        satrec.em = satrec.ecco;
        satrec.inclm = satrec.inclo;
        if (satrec.method == 'd') {
            tc = satrec.t;
            SGP4.dspace(tc, satrec);
        }
        if (satrec.nm <= 0.0) {
            satrec.error = 2;
            return false;
        }
        satrec.am = Math.pow(satrec.xke / satrec.nm, x2o3) * tempa * tempa;
        satrec.nm = satrec.xke / Math.pow(satrec.am, 1.5);
        satrec.em -= tempe;
        if (satrec.em >= 1.0 || satrec.em < -0.001) {
            satrec.error = 1;
            return false;
        }
        if (satrec.em < 1.0E-6) {
            satrec.em = 1.0E-6;
        }
        satrec.mm += satrec.no_unkozai * templ;
        double xlm = satrec.mm + satrec.argpm + satrec.nodem;
        satrec.emsq = satrec.em * satrec.em;
        temp = 1.0 - satrec.emsq;
        satrec.nodem = SGP4.fmod(satrec.nodem, Math.PI * 2);
        satrec.argpm = SGP4.fmod(satrec.argpm, Math.PI * 2);
        xlm = SGP4.fmod(xlm, Math.PI * 2);
        satrec.mm = SGP4.fmod(xlm - satrec.argpm - satrec.nodem, Math.PI * 2);
        satrec.am = satrec.am;
        satrec.em = satrec.em;
        satrec.im = satrec.inclm;
        satrec.Om = satrec.nodem;
        satrec.om = satrec.argpm;
        satrec.mm = satrec.mm;
        satrec.nm = satrec.nm;
        satrec.sinim = Math.sin(satrec.inclm);
        satrec.cosim = Math.cos(satrec.inclm);
        satrec.ep = satrec.em;
        double xincp = satrec.inclm;
        satrec.inclp = satrec.inclm;
        satrec.argpp = satrec.argpm;
        satrec.nodep = satrec.nodem;
        satrec.mp = satrec.mm;
        double sinip = satrec.sinim;
        double cosip = satrec.cosim;
        if (satrec.method == 'd') {
            SGP4.dpper(satrec.e3, satrec.ee2, satrec.peo, satrec.pgho, satrec.pho, satrec.pinco, satrec.plo, satrec.se2, satrec.se3, satrec.sgh2, satrec.sgh3, satrec.sgh4, satrec.sh2, satrec.sh3, satrec.si2, satrec.si3, satrec.sl2, satrec.sl3, satrec.sl4, satrec.t, satrec.xgh2, satrec.xgh3, satrec.xgh4, satrec.xh2, satrec.xh3, satrec.xi2, satrec.xi3, satrec.xl2, satrec.xl3, satrec.xl4, satrec.zmol, satrec.zmos, 'n', satrec, satrec.operationmode);
            xincp = satrec.inclp;
            if (xincp < 0.0) {
                xincp = -xincp;
                satrec.nodep += Math.PI;
                satrec.argpp -= Math.PI;
            }
            if (satrec.ep < 0.0 || satrec.ep > 1.0) {
                satrec.error = 3;
                return false;
            }
        }
        if (satrec.method == 'd') {
            sinip = Math.sin(xincp);
            cosip = Math.cos(xincp);
            satrec.aycof = -0.5 * satrec.j3oj2 * sinip;
            satrec.xlcof = Math.abs(cosip + 1.0) > 1.5E-12 ? -0.25 * satrec.j3oj2 * sinip * (3.0 + 5.0 * cosip) / (1.0 + cosip) : -0.25 * satrec.j3oj2 * sinip * (3.0 + 5.0 * cosip) / 1.5E-12;
        }
        double axnl = satrec.ep * Math.cos(satrec.argpp);
        temp = 1.0 / (satrec.am * (1.0 - satrec.ep * satrec.ep));
        double aynl = satrec.ep * Math.sin(satrec.argpp) + temp * satrec.aycof;
        double xl = satrec.mp + satrec.argpp + satrec.nodep + temp * satrec.xlcof * axnl;
        double eo1 = u = SGP4.fmod(xl - satrec.nodep, Math.PI * 2);
        double tem5 = 9999.9;
        double sineo1 = 0.0;
        double coseo1 = 0.0;
        for (int ktr = 1; Math.abs(tem5) >= 1.0E-12 && ktr <= 10; ++ktr) {
            sineo1 = Math.sin(eo1);
            coseo1 = Math.cos(eo1);
            tem5 = 1.0 - coseo1 * axnl - sineo1 * aynl;
            if (Math.abs(tem5 = (u - aynl * coseo1 + axnl * sineo1 - eo1) / tem5) >= 0.95) {
                tem5 = tem5 > 0.0 ? 0.95 : -0.95;
            }
            eo1 += tem5;
        }
        double ecose = axnl * coseo1 + aynl * sineo1;
        double esine = axnl * sineo1 - aynl * coseo1;
        double el2 = axnl * axnl + aynl * aynl;
        double pl = satrec.am * (1.0 - el2);
        if (pl < 0.0) {
            satrec.error = 4;
            return false;
        }
        double rl = satrec.am * (1.0 - ecose);
        double rdotl = Math.sqrt(satrec.am) * esine / rl;
        double rvdotl = Math.sqrt(pl) / rl;
        double betal = Math.sqrt(1.0 - el2);
        temp = esine / (1.0 + betal);
        double sinu = satrec.am / rl * (sineo1 - aynl - axnl * temp);
        double cosu = satrec.am / rl * (coseo1 - axnl + aynl * temp);
        double su = Math.atan2(sinu, cosu);
        double sin2u = (cosu + cosu) * sinu;
        double cos2u = 1.0 - 2.0 * sinu * sinu;
        temp = 1.0 / pl;
        double temp1 = 0.5 * satrec.j2 * temp;
        double temp2 = temp1 * temp;
        if (satrec.method == 'd') {
            double cosisq = cosip * cosip;
            satrec.con41 = 3.0 * cosisq - 1.0;
            satrec.x1mth2 = 1.0 - cosisq;
            satrec.x7thm1 = 7.0 * cosisq - 1.0;
        }
        mrt = rl * (1.0 - 1.5 * temp2 * betal * satrec.con41) + 0.5 * temp1 * satrec.x1mth2 * cos2u;
        double xnode = satrec.nodep + 1.5 * temp2 * cosip * sin2u;
        double xinc = xincp + 1.5 * temp2 * cosip * sinip * cos2u;
        double mvt = rdotl - satrec.nm * temp1 * satrec.x1mth2 * sin2u / satrec.xke;
        double rvdot = rvdotl + satrec.nm * temp1 * (satrec.x1mth2 * cos2u + 1.5 * satrec.con41) / satrec.xke;
        double sinsu = Math.sin(su -= 0.25 * temp2 * satrec.x7thm1 * sin2u);
        double cossu = Math.cos(su);
        double snod = Math.sin(xnode);
        double cnod = Math.cos(xnode);
        double sini = Math.sin(xinc);
        double cosi = Math.cos(xinc);
        double xmx = -snod * cosi;
        double xmy = cnod * cosi;
        double ux = xmx * sinsu + cnod * cossu;
        double uy = xmy * sinsu + snod * cossu;
        double uz = sini * sinsu;
        double vx = xmx * cossu - cnod * sinsu;
        double vy = xmy * cossu - snod * sinsu;
        double vz = sini * cossu;
        r[0] = mrt * ux * satrec.radiusearthkm;
        r[1] = mrt * uy * satrec.radiusearthkm;
        r[2] = mrt * uz * satrec.radiusearthkm;
        v[0] = (mvt * ux + rvdot * vx) * vkmpersec;
        v[1] = (mvt * uy + rvdot * vy) * vkmpersec;
        v[2] = (mvt * uz + rvdot * vz) * vkmpersec;
        if (mrt < 1.0) {
            satrec.error = 6;
            return false;
        }
        return true;
    }

    public static void getgravconst(int whichconst, ElsetRec rec) {
        rec.whichconst = whichconst;
        switch (whichconst) {
            case 1: {
                rec.mu = 398600.79964;
                rec.radiusearthkm = 6378.135;
                rec.xke = 0.0743669161;
                rec.tumin = 1.0 / rec.xke;
                rec.j2 = 0.001082616;
                rec.j3 = -2.53881E-6;
                rec.j4 = -1.65597E-6;
                rec.j3oj2 = rec.j3 / rec.j2;
                break;
            }
            case 2: {
                rec.mu = 398600.8;
                rec.radiusearthkm = 6378.135;
                rec.xke = 60.0 / Math.sqrt(rec.radiusearthkm * rec.radiusearthkm * rec.radiusearthkm / rec.mu);
                rec.tumin = 1.0 / rec.xke;
                rec.j2 = 0.001082616;
                rec.j3 = -2.53881E-6;
                rec.j4 = -1.65597E-6;
                rec.j3oj2 = rec.j3 / rec.j2;
                break;
            }
            default: {
                rec.mu = 398600.5;
                rec.radiusearthkm = 6378.137;
                rec.xke = 60.0 / Math.sqrt(rec.radiusearthkm * rec.radiusearthkm * rec.radiusearthkm / rec.mu);
                rec.tumin = 1.0 / rec.xke;
                rec.j2 = 0.00108262998905;
                rec.j3 = -2.53215306E-6;
                rec.j4 = -1.61098761E-6;
                rec.j3oj2 = rec.j3 / rec.j2;
            }
        }
    }

    protected static double fmod(double numer, double denom) {
        long tquot = (long)Math.floor(numer / denom);
        return numer - (double)tquot * denom;
    }

    public static double gstime(double jdut1) {
        double tut1 = (jdut1 - 2451545.0) / 36525.0;
        double temp = -6.2E-6 * tut1 * tut1 * tut1 + 0.093104 * tut1 * tut1 + 3.164400184812866E9 * tut1 + 67310.54841;
        if ((temp = SGP4.fmod(temp * (Math.PI / 180) / 240.0, Math.PI * 2)) < 0.0) {
            temp += Math.PI * 2;
        }
        return temp;
    }

    public static double[] jday(int year, int mon, int day, int hr, int minute, double sec) {
        double jd = 0.0;
        double jdFrac = 0.0;
        jd = 367.0 * (double)year - Math.floor(7.0 * ((double)year + Math.floor((double)(mon + 9) / 12.0)) * 0.25) + Math.floor((double)(275 * mon) / 9.0) + (double)day + 1721013.5;
        jdFrac = (sec + (double)minute * 60.0 + (double)hr * 3600.0) / 86400.0;
        if (Math.abs(jdFrac) > 1.0) {
            double dtt = Math.floor(jdFrac);
            jd += dtt;
            jdFrac -= dtt;
        }
        return new double[]{jd, jdFrac};
    }
}

