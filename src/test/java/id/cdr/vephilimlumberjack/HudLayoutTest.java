package id.cdr.vephilimlumberjack;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class HudLayoutTest {
    private TimingEngine.Frame frame(int pointer, int target, int good, int perfect) {
        return new TimingEngine.Frame(pointer,target,good,perfect,0,0,0,300,TimingEngine.Status.ACTIVE);
    }
    @Test void timingContainsEdgesAnd31Cells() {
        String bar=HudLayout.timing(frame(0,15,4,1));
        assertEquals(66,bar.length());
        assertEquals(HudLayout.TIMING_LEFT,bar.charAt(0));
        assertEquals(HudLayout.TIMING_RIGHT,bar.charAt(64));
        for(int i=1;i<66;i+=2) assertEquals(HudLayout.SPACING,bar.charAt(i));
    }
    @Test void everyPointerAndTargetCombinationHasExactlyOnePointer() {
        for(int t=0;t<31;t++) for(int p=0;p<31;p++) {
            String bar=HudLayout.timing(frame(p,t,4,1));
            int count=0;
            for(int i=0;i<31;i++) {
                char g=bar.charAt(2+2*i);
                int d=Math.abs(t-i);
                int zone=d<=1?2:d<=4?1:0;
                assertEquals((char)(0xE102+zone*2+(i==p?1:0)),g);
                if ((g-0xE102)%2==1) count++;
            }
            assertEquals(1,count);
        }
    }
    @Test void customRadiusIsRespected() {
        String bar=HudLayout.timing(frame(15,15,2,0));
        assertEquals((char)0xE107,bar.charAt(2+30));
        assertEquals((char)0xE104,bar.charAt(2+28));
        assertEquals((char)0xE102,bar.charAt(2+24));
    }
    @Test void processingExactPixelWidthForEveryPercent() {
        for(int p=0;p<=100;p++) {
            String bar=HudLayout.processing(p);
            int sum=0;
            for(int i=0;i<31;i++) sum+=bar.charAt(2+2*i)-0xE112;
            assertEquals(p*248/100,sum);
        }
    }
    @Test void processingClampsOutOfRange() {
        assertEquals(HudLayout.processing(0),HudLayout.processing(-5));
        assertEquals(HudLayout.processing(100),HudLayout.processing(105));
    }
    @Test void comboUsesActiveAndInactiveAndCapsDisplay() {
        assertEquals(""+HudLayout.COMBO_ON+HudLayout.COMBO_ON+HudLayout.COMBO_OFF,HudLayout.combo(2,3));
        assertEquals("",HudLayout.combo(2,20));
    }
    @Test void allStageIconsAndFeedbackAreMapped() {
        assertEquals(3,java.util.Arrays.stream(TimingEngine.Stage.values()).map(HudLayout::icon).distinct().count());
        assertEquals(4,java.util.stream.Stream.of("GOOD","PERFECT","MISS","COMPLETE").map(HudLayout::feedback).distinct().count());
    }
    @Test void exactItemsAdderNamespaceAndIdAllowlist() {
        for(String id:java.util.List.of("pile_of_logs","wood_planks","wood_bark","wooden_box"))
            assertEquals(id,ItemsAdderBridge.localId("vephilim_lumberjack:"+id));
        assertNull(ItemsAdderBridge.localId("other:wood_planks"));
        assertNull(ItemsAdderBridge.localId("vephilim_lumberjack:wood_box"));
        assertNull(ItemsAdderBridge.localId("vephilim_lumberjack:vephilim_timber"));
        assertNull(ItemsAdderBridge.localId(null));
    }
}
