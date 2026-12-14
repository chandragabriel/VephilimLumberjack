package id.cdr.vephilimlumberjack;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class HardeningTest{
 @Test void conversionInventoryTypesCovered(){
  for(String type:List.of("FURNACE","SMOKER","BLAST_FURNACE","CRAFTER","WORKBENCH","MERCHANT","ANVIL","SMITHING","STONECUTTER","BREWING"))
   assertTrue(ProductionProtection.processor(type));
 }
 @Test void ordinaryStorageRemainsAvailable(){
  for(String type:List.of("CHEST","BARREL","HOPPER","SHULKER_BOX","PLAYER"))assertFalse(ProductionProtection.processor(type));
 }
 @Test void thirtySessions(){simulate(30);}
 @Test void fiftySessions(){simulate(50);}
 @Test void hundredSessions(){simulate(100);}
 private void simulate(int count){
  List<TimingEngine> sessions=new ArrayList<>();
  var rules=new TimingEngine.Rules(300,3,0,5,30,30,4,1);
  for(int i=0;i<count;i++)sessions.add(new TimingEngine(TimingEngine.Stage.values()[i%3],rules,new Random(i),0));
  long claims=0;List<ProcessingGate> gates=new ArrayList<>();
  for(int i=0;i<count;i++)gates.add(new ProcessingGate(0,200));
  for(int tick=0;tick<=300;tick++)for(int i=0;i<count;i++){
   var engine=sessions.get(i);engine.frame(tick);
   if(gates.get(i).claim(tick))claims++;
  }
  assertEquals(count,claims);
  for(var engine:sessions)assertEquals(TimingEngine.Status.FAILED,engine.status());
  for(var gate:gates)assertFalse(gate.claim(400));
 }
}
