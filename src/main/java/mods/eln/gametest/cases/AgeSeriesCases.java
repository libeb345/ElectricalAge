package mods.eln.gametest.cases;

import mods.eln.Eln;
import mods.eln.gametest.TestCase;
import mods.eln.gametest.TestContext;
import mods.eln.misc.Direction;
import mods.eln.misc.LRDU;
import mods.eln.node.NodeBase;
import mods.eln.sixnode.lampsupply.LampSupplyElement;
import mods.eln.transparentnode.festive.FestiveElement;
import mods.eln.transparentnode.nixietube.NixieTubeElement;

import java.util.List;

/** Cases for the age-series (1.7.10 fork) devices ported in Phase Q. */
public final class AgeSeriesCases {
    private AgeSeriesCases() {
    }

    public static void addTo(List<TestCase> cases) {
        cases.add(new NixieTubeCase());
        cases.add(new FestiveCase());
    }

    static final int NIXIE_TUBE = 7 + (117 << 6);
    static final int CHRISTMAS_TREE = 0 + (69 << 6);
    static final int HOLIDAY_CANDLE = 1 + (69 << 6);
    static final int STRING_LIGHTS = 2 + (69 << 6);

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

    /**
     * The age-series festive devices (Phase Q): Christmas Tree (with its multiblock ghost), Holiday Candle and
     * String Lights (on a wall), all driven by a lamp supply channel. At 200 V on that channel they light the room;
     * below about 180 V they stay dark.
     */
    static final class FestiveCase implements TestCase {
        FestiveElement tree, candle, lights;
        LampSupplyElement supply;
        String ch;

        public String name() {
            return "ageseries festive devices";
        }

        public int width() {
            return 9;
        }

        public int height() {
            return 7;   // the Christmas Tree's ghost reaches 3 blocks above it (floor_9x7x7)
        }

        public int depth() {
            return 7;
        }

        public void build(TestContext ctx) {
            ch = "eln selftest xmas " + System.nanoTime();
            // the tree's ghost (placed with its front ZN) covers x-1..x+1, z..z+2 and three blocks above
            tree = (FestiveElement) ctx.placeTransparent(CHRISTMAS_TREE, ctx.at(4, 1, 3));
            tree.setPowerChannel(ch);
            candle = (FestiveElement) ctx.placeTransparent(HOLIDAY_CANDLE, ctx.at(1, 1, 1));
            candle.setPowerChannel(ch);
            ctx.floor(ctx.at(8, 1, 1));   // the wall the string lights hang on
            lights = (FestiveElement) ctx.placeTransparent(STRING_LIGHTS, ctx.at(7, 1, 1));
            lights.setPowerChannel(ch);
            Wp9aCases.source(ctx, Wp9aCases.SOURCE, 6, 0, 50);
            ctx.placeSix(Wp9aCases.LV_CABLE, ctx.at(5, 1, 0));
            supply = (LampSupplyElement) ctx.placeSix(Ids.six("Lamp Supply"), ctx.at(4, 1, 0));
            Wp9aCases.orient(supply, f -> f, Direction.XP);
            supply.networkUnserialize(ctx.stream(o -> {
                o.writeByte(LampSupplyElement.setPowerName);
                o.writeByte(0);
                o.writeUTF(ch);
            }));
        }

        public void measure(TestContext ctx) {
            var treeD = (mods.eln.transparentnode.festive.ChristmasTreeDescriptor) tree.getDescriptor();
            var lightsD = (mods.eln.transparentnode.festive.StringLightsDescriptor) lights.getDescriptor();
            ctx.check("festive: tree has its multiblock ghost, string lights hang on a wall and not the floor",
                treeD.hasGhostGroup() && lightsD.mustHaveWall() && !lightsD.mustHaveFloor(),
                "ghost " + treeD.hasGhostGroup() + ", wall " + lightsD.mustHaveWall() + ", floor " + lightsD.mustHaveFloor());
            ctx.check("festive: no cable connection of their own",
                tree.getElectricalLoad(tree.front, LRDU.Down) == null && tree.getConnectionMask(tree.front, LRDU.Down) == 0,
                "load " + tree.getElectricalLoad(tree.front, LRDU.Down));
            ctx.check("festive: the lamp supply channel is on, 50 V is too low to light them",
                supply.getChannelState(0) && tree.node.getLightValue() == 0 && candle.node.getLightValue() == 0
                    && lights.node.getLightValue() == 0,
                "channel " + supply.getChannelState(0) + ", supply " + supply.powerLoad.getU() + " V, light "
                    + tree.node.getLightValue());

            supply.powerLoad.setU(200.0);
            for (FestiveElement e : new FestiveElement[]{tree, candle, lights}) e.getProcess().process(0.1);
            ctx.check("festive: 200 V on the xmas channel lights all three",
                tree.node.getLightValue() > 4 && candle.node.getLightValue() > 4 && lights.node.getLightValue() > 4,
                "light " + tree.node.getLightValue() + "/" + candle.node.getLightValue() + "/" + lights.node.getLightValue());

            supply.powerLoad.setU(100.0);
            for (FestiveElement e : new FestiveElement[]{tree, candle, lights}) e.getProcess().process(0.1);
            ctx.check("festive: 100 V is below the lit threshold (dark again)",
                tree.node.getLightValue() == 0 && candle.node.getLightValue() == 0 && lights.node.getLightValue() == 0,
                "light " + tree.node.getLightValue() + "/" + candle.node.getLightValue() + "/" + lights.node.getLightValue());
        }
    }
}
