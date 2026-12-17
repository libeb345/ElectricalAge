package mods.eln.gametest.cases;

import mods.eln.Eln;
import mods.eln.gametest.TestCase;
import mods.eln.gametest.TestContext;
import mods.eln.misc.Direction;
import mods.eln.misc.LRDU;
import mods.eln.node.NodeBase;
import mods.eln.transparentnode.nixietube.NixieTubeElement;

import java.util.List;

/** Cases for the age-series (1.7.10 fork) devices ported in Phase Q. */
public final class AgeSeriesCases {
    private AgeSeriesCases() {
    }

    public static void addTo(List<TestCase> cases) {
        cases.add(new NixieTubeCase());
    }

    static final int NIXIE_TUBE = 7 + (117 << 6);

    /**
     * The Nixie Tube (age-series): digit on the back, dots on the front, blank on the other sides; the three signal
     * inputs sit on the bottom pin of their face. Its process reads the inputs every slow step.
     */
    static final class NixieTubeCase implements TestCase {
        NixieTubeElement tube;

        public String name() {
            return "ageseries nixie tube";
        }

        public int width() {
            return 3;
        }

        public void build(TestContext ctx) {
            tube = (NixieTubeElement) ctx.placeTransparent(NIXIE_TUBE, ctx.at(1, 1, 1));
        }

        public void measure(TestContext ctx) {
            Direction f = tube.front;
            boolean loads = tube.getElectricalLoad(f, LRDU.Down) == tube.getDotsIn()
                && tube.getElectricalLoad(f.getInverse(), LRDU.Down) == tube.getDigitIn()
                && tube.getElectricalLoad(f.left(), LRDU.Down) == tube.getBlankIn()
                && tube.getElectricalLoad(f, LRDU.Up) == null;
            boolean masks = tube.getConnectionMask(f, LRDU.Down) == NodeBase.maskElectricalInputGate
                && tube.getConnectionMask(f, LRDU.Up) == 0;
            ctx.check("nixie tube: digit on the back, dots on the front, blank on the sides, on the bottom pin",
                loads && masks, "loads " + loads + ", masks " + masks);

            // 75 % digit -> 7; half the dots range -> 2 (high); blank input low -> not blank
            tube.getDigitIn().setU(0.75 * Eln.SVU);
            tube.getDotsIn().setU(0.5 * Eln.SVU);
            tube.getBlankIn().setU(0.0);
            tube.getProcess().process(0.05);
            ctx.check("nixie tube: 0.75 SVU digit is 7, 0.5 SVU dots is 2, blank low is off",
                tube.getLastDigit() == 7 && tube.getLastDots() == 2 && !tube.getLastBlank(),
                "digit " + tube.getLastDigit() + ", dots " + tube.getLastDots() + ", blank " + tube.getLastBlank());

            // over-range clamps: digit 9, dots 3 (both), blank on at half
            tube.getDigitIn().setU(Eln.SVU * 1.5);
            tube.getDotsIn().setU(Eln.SVU);
            tube.getBlankIn().setU(0.5 * Eln.SVU);
            tube.getProcess().process(0.05);
            ctx.check("nixie tube: full digit and dots clamp to 9 and 3, half signal blanks it",
                tube.getLastDigit() == 9 && tube.getLastDots() == 3 && tube.getLastBlank(),
                "digit " + tube.getLastDigit() + ", dots " + tube.getLastDots() + ", blank " + tube.getLastBlank());
        }
    }
}
