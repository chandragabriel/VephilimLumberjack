package id.cdr.vephilimlumberjack;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
class SaleJournalTest{
 @TempDir Path dir;
 @Test void pendingSurvivesRestart()throws Exception{
   UUID p=UUID.randomUUID(),t=UUID.randomUUID();
   var j=new SaleJournal(dir);j.prepare(p,t,y->y.set("amount","40"));
   assertTrue(new SaleJournal(dir).blocked(p));assertEquals(1,j.pending().size());
 }
 @Test void refusesDuplicatePrepare()throws Exception{
   UUID p=UUID.randomUUID();var j=new SaleJournal(dir);j.prepare(p,UUID.randomUUID(),y->{});
   assertThrows(java.io.IOException.class,()->j.prepare(p,UUID.randomUUID(),y->{}));
 }
 @Test void mismatchedIdCannotResolve()throws Exception{
   UUID p=UUID.randomUUID(),t=UUID.randomUUID();var j=new SaleJournal(dir);j.prepare(p,t,y->{});
   assertThrows(java.io.IOException.class,()->j.finish(p,UUID.randomUUID(),"PAID"));assertTrue(j.blocked(p));
 }
 @Test void paidArchivedAndUnblocked()throws Exception{
   UUID p=UUID.randomUUID(),t=UUID.randomUUID();var j=new SaleJournal(dir);j.prepare(p,t,y->y.set("amount","40"));
   j.finish(p,t,"PAID");assertFalse(new SaleJournal(dir).blocked(p));assertTrue(Files.exists(dir.resolve("sale-journal/archive/"+t+".yml")));
 }
 @Test void explicitRejectionArchived()throws Exception{
   UUID p=UUID.randomUUID(),t=UUID.randomUUID();var j=new SaleJournal(dir);j.prepare(p,t,y->{});
   j.finish(p,t,"REJECTED");assertFalse(j.blocked(p));
 }
 @Test void manualReconciliationDoesNotReplay()throws Exception{
   UUID p=UUID.randomUUID(),t=UUID.randomUUID();var j=new SaleJournal(dir);j.prepare(p,t,y->{});
   j.finish(p,t,"MANUALLY_RECONCILED");assertFalse(j.blocked(p));assertTrue(j.pending().isEmpty());
 }
 @Test void invalidOutcomeCannotRelease()throws Exception{
   UUID p=UUID.randomUUID(),t=UUID.randomUUID();var j=new SaleJournal(dir);j.prepare(p,t,y->{});
   assertThrows(IllegalArgumentException.class,()->j.finish(p,t,"UNKNOWN"));assertTrue(j.blocked(p));
 }
 @Test void corruptRecordFailsClosed()throws Exception{
   UUID p=UUID.randomUUID(),t=UUID.randomUUID();var j=new SaleJournal(dir);
   Files.writeString(dir.resolve("sale-journal/pending/"+p+".yml"),"bad: [");
   assertTrue(j.blocked(p));assertThrows(java.io.IOException.class,()->j.finish(p,t,"PAID"));
 }
 @Test void archiveFailureLeavesPending()throws Exception{
   UUID p=UUID.randomUUID(),t=UUID.randomUUID();var j=new SaleJournal(dir);j.prepare(p,t,y->{});
   Files.createDirectory(dir.resolve("sale-journal/archive/"+t+".yml"));
   assertThrows(java.io.IOException.class,()->j.finish(p,t,"PAID"));assertTrue(j.blocked(p));
 }
}
