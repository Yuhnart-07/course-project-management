package vn.edu.ptit.courseproject.support.seed;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.util.*;
import javax.sql.DataSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;
import static vn.edu.ptit.courseproject.support.seed.SeedPlan.check;

public final class SeedImporter {
    private final JdbcTemplate db;
    private final PasswordEncoder encoder;
    private final TransactionTemplate tx;

    public SeedImporter(DataSource source, PasswordEncoder encoder) {
        this.db = new JdbcTemplate(source);
        this.encoder = encoder;
        this.tx = new TransactionTemplate(new DataSourceTransactionManager(source));
    }

    public void load(SeedSettings settings) throws IOException {
        var plan = SeedPlan.load();
        var store = new SeedFileStore(settings, plan);
        try {
            tx.executeWithoutResult(status -> {
                try {
                    var tables = lock();
                    if (reconcile(store, tables)) {
                        check(encoder.matches(settings.password(), db.queryForObject(
                                "select password_hash from accounts where username='admin01'", String.class)));
                        return;
                    }
                    prepare(settings, plan);
                    for (String script : plan.scripts()) {
                        if (script.startsWith("10_")) store.begin(db.queryForObject(
                                "select pg_current_xact_id()::text", String.class), databaseInstance());
                        db.execute(new String(SeedPlan.read(script), StandardCharsets.UTF_8));
                    }
                    check(db.queryForObject("select count(*) from submissions",Integer.class)==plan.files().size());
                    store.recordSnapshot(snapshot(tables));
                } catch (IOException ex) { throw new UncheckedIOException(ex); }
            });
        } finally {
            // A fresh transaction also handles a lost commit acknowledgement.
            tx.executeWithoutResult(status -> {
                try {
                    var tables = lock();
                    if (store.pendingXid(databaseInstance())!=null) reconcile(store,tables);
                } catch (IOException ex) { throw new UncheckedIOException(ex); }
            });
        }
    }

    private List<String> lock() {
        db.execute("select pg_advisory_xact_lock(330005)");
        db.execute("set local time zone 'Asia/Ho_Chi_Minh'");
        check(db.queryForObject("select current_schema()='public' and count(*)=16 and bool_and(success) from flyway_schema_history",Boolean.class));
        var tables = db.queryForList("select tablename from pg_tables where schemaname='public' and tablename<>'flyway_schema_history' order by tablename", String.class);
        check(tables.size()==33 && tables.stream().allMatch(t -> t.matches("[a-z_]+")));
        db.execute("lock table "+String.join(",",tables)+" in share row exclusive mode");
        return tables;
    }

    // XIDs alone can coincide across databases. After a server restart require manual review.
    private String databaseInstance() {
        return db.queryForObject("""
                select encode(sha256(convert_to(concat_ws('|', current_database(), oid,
                    extract(epoch from pg_postmaster_start_time())), 'UTF8')), 'hex')
                from pg_database where datname=current_database()
                """, String.class);
    }

    private boolean reconcile(SeedFileStore store, List<String> tables) throws IOException {
        String xid = store.pendingXid(databaseInstance());
        boolean populated = tables.stream().anyMatch(t -> db.queryForObject("select exists(select from "+t+")",Boolean.class));
        if (xid!=null) {
            String state = db.queryForObject("select pg_xact_status(?::xid8)",String.class,xid);
            if (!populated && "aborted".equals(state)) store.rollback();
            else check(populated && "committed".equals(state));
        }
        if (populated) store.finish(snapshot(tables));
        return populated;
    }

    private String snapshot(List<String> tables) {
        StringBuilder data = new StringBuilder();
        for (String t : tables) {
            data.append(t).append(db.queryForObject("select jsonb_agg(to_jsonb(r) order by to_jsonb(r))::text from "+t+" r",String.class));
        }
        return SeedPlan.hash(data.toString().getBytes(StandardCharsets.UTF_8));
    }

    private void prepare(SeedSettings settings, SeedPlan plan) {
        db.execute("create temporary table seed_clock(t timestamptz) on commit drop");
        db.update("insert into seed_clock values (?)", Timestamp.from(settings.time()));
        db.execute("create temporary table seed_people(login text,label text,role text,hash text) on commit drop");
        people("admin","ADMIN",2,settings);
        people("gv","LECTURER",10,settings);
        people("sv","STUDENT",90,settings);
        db.execute("create temporary table seed_files(class_no int,team int,kind text,rev int,key text,filename text,mime text,bytes int,sha text) on commit drop");
        for (var f : plan.files()) {
            db.update("insert into seed_files values (?,?,?,?,?,?,?,?,?)", f.course(),f.team(),f.kind(),f.rev(),
                    f.key(),f.name(),f.mime(),f.size(),f.sha());
        }
    }

    private void people(String prefix,String role,int count,SeedSettings settings) {
        for (int i=1;i<=count;i++) {
            db.update("insert into seed_people values (?,?,?,?)",prefix+String.format(Locale.ROOT,"%02d",i),
                    demoName(prefix, i),role,encoder.encode(settings.password()));
        }
    }
    private static String demoName(String prefix, int index) {
        if (prefix.equals("admin")) return index == 1 ? "Trần Minh Anh" : "Nguyễn Quốc Huy";
        String[] families = {"Nguyễn", "Trần", "Phạm", "Lê", "Võ", "Đặng", "Bùi", "Đỗ", "Hoàng", "Phan"};
        String[] names = {"Hà My", "Minh Khang", "Ngọc Lan", "Quang Vinh", "Bảo Ngọc",
                "Đức Anh", "Thanh Tú", "Khánh Linh", "Gia Bảo", "Thu Hà"};
        int row = prefix.equals("gv") ? 9 : (index - 1) / families.length;
        int column = (index - 1) % families.length;
        return families[column] + " " + names[(column + row) % names.length];
    }
}
