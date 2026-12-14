package id.cdr.vephilimlumberjack;

import org.bukkit.configuration.file.YamlConfiguration;
import java.io.IOException;
import java.nio.file.*;
import java.nio.channels.FileChannel;
import java.util.*;
import java.util.function.Consumer;

/** Durable evidence and fail-closed quarantine. Never replays Vault operations. */
final class SaleJournal {
    private final Path pending, archive;
    SaleJournal(Path directory) throws IOException {
        pending=directory.resolve("sale-journal").resolve("pending");
        archive=directory.resolve("sale-journal").resolve("archive");
        Files.createDirectories(pending);Files.createDirectories(archive);
    }
    private Path file(UUID player){return pending.resolve(player+".yml");}
    boolean blocked(UUID player){return !Files.notExists(file(player));}
    void prepare(UUID player,UUID transaction,Consumer<YamlConfiguration> details) throws IOException {
        if(blocked(player))throw new IOException("Unresolved transaction");
        YamlConfiguration yaml=new YamlConfiguration();
        details.accept(yaml);
        yaml.set("player",player.toString());yaml.set("transaction",transaction.toString());
        yaml.set("status","PREPARED");yaml.set("created-at",System.currentTimeMillis());
        write(file(player),yaml,false);
    }
    List<String> pending() throws IOException {
        try(var stream=Files.list(pending)){
            return stream.filter(p->p.getFileName().toString().endsWith(".yml"))
                .map(p->p.getFileName().toString()).sorted().toList();
        }
    }
    void finish(UUID player,UUID transaction,String outcome) throws IOException {
        if(!Set.of("PAID","REJECTED","MANUALLY_RECONCILED").contains(outcome))throw new IllegalArgumentException("Invalid outcome");
        Path source=file(player);
        YamlConfiguration yaml=new YamlConfiguration();
        try{yaml.load(source.toFile());}
        catch(org.bukkit.configuration.InvalidConfigurationException ex){throw new IOException("Invalid pending record",ex);}
        if(!transaction.toString().equals(yaml.getString("transaction"))||!player.toString().equals(yaml.getString("player")))
            throw new IOException("Transaction identity mismatch");
        Path destination=archive.resolve(transaction+".yml");
        yaml.set("status",outcome);yaml.set("resolved-at",System.currentTimeMillis());
        // Write archive first, leaving pending on any failure. Retry is allowed for the same record/outcome.
        if(Files.exists(destination)){
            YamlConfiguration prior=new YamlConfiguration();
            try{prior.load(destination.toFile());}
            catch(org.bukkit.configuration.InvalidConfigurationException ex){throw new IOException("Invalid archive record",ex);}
            if(!transaction.toString().equals(prior.getString("transaction"))||!player.toString().equals(prior.getString("player")))
                throw new IOException("Archive identity mismatch");
            if(!outcome.equals(prior.getString("status"))&&!outcome.equals("MANUALLY_RECONCILED"))
                throw new IOException("Archive outcome mismatch");
        }else write(destination,yaml,false);
        Files.delete(source);
    }
    private static void write(Path destination,YamlConfiguration yaml,boolean replace) throws IOException {
        Path temp=Files.createTempFile(destination.getParent(),"journal-",".tmp");
        try{
            yaml.save(temp.toFile());
            try(FileChannel channel=FileChannel.open(temp,StandardOpenOption.WRITE)){channel.force(true);}
            if(!replace&&Files.exists(destination))throw new FileAlreadyExistsException(destination.toString());
            try{Files.move(temp,destination,StandardCopyOption.ATOMIC_MOVE);}
            catch(AtomicMoveNotSupportedException ex){Files.move(temp,destination);}
        }finally{Files.deleteIfExists(temp);}
    }
}
