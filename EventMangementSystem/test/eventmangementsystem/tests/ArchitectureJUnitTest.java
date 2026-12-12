package eventmangementsystem.tests;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import eventmangementsystem.util.KeyValuePair;
import org.junit.BeforeClass;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Guards the package structure produced by the refactoring: no package
 * dependency cycles, and the dependency rules the cycles were removed with.
 *
 * It reads the production sources (src/, relative to the project folder,
 * which is the working directory NetBeans uses for tests) and records every
 * reference to another project package: imports and fully qualified names.
 * JDepend measures the same thing on bytecode; this test keeps a regression
 * from slipping in between two metric runs.
 */
public class ArchitectureJUnitTest {

    private static final String ROOT = "eventmangementsystem";
    private static final Pattern REF = Pattern.compile("\\b(" + ROOT + "(?:\\.[a-z][a-z0-9]*)*)\\.[A-Z]");
    /** package -> referenced packages (ArrayList + KeyValuePair, as in the application). */
    private static final ArrayList<KeyValuePair<String, ArrayList<String>>> GRAPH = new ArrayList<>();

    @BeforeClass public static void readSources() throws IOException {
        Path src = Paths.get("src");
        assertTrue("run the tests from the project folder (src/ not found)", Files.isDirectory(src));
        List<Path> files;
        try (Stream<Path> walk = Files.walk(src)) {
            files = walk.filter(p -> p.toString().endsWith(".java")).collect(Collectors.toList());
        }
        for (Path f : files) {
            String text = new String(Files.readAllBytes(f), StandardCharsets.UTF_8);
            Matcher pm = Pattern.compile("^\\s*package\\s+([\\w.]+)\\s*;", Pattern.MULTILINE).matcher(text);
            if (!pm.find()) continue;
            String pkg = pm.group(1);
            String code = text.replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("//[^\\n]*", "")
                    .replaceAll("\"(?:[^\"\\\\\\n]|\\\\.)*\"", "\"\"");
            ArrayList<String> targets = edges(pkg);
            Matcher m = REF.matcher(code);
            while (m.find()) {
                String to = m.group(1);
                if (!to.equals(pkg) && !targets.contains(to)) targets.add(to);
            }
        }
    }

    private static ArrayList<String> edges(String pkg) {
        ArrayList<String> list = KeyValuePair.valueOf(GRAPH, pkg);
        if (list == null) {
            list = new ArrayList<>();
            GRAPH.add(new KeyValuePair<>(pkg, list));
        }
        return list;
    }

    private static boolean reaches(String from, String to, ArrayList<String> seen) {
        ArrayList<String> next = KeyValuePair.valueOf(GRAPH, from);
        if (next == null) return false;
        for (String n : next) {
            if (n.equals(to)) return true;
            if (!seen.contains(n)) {
                seen.add(n);
                if (reaches(n, to, seen)) return true;
            }
        }
        return false;
    }

    @Test public void projectPackagesHaveNoDependencyCycles() {
        ArrayList<String> cyclic = new ArrayList<>();
        for (KeyValuePair<String, ArrayList<String>> node : GRAPH) {
            if (reaches(node.getKey(), node.getKey(), new ArrayList<>())) cyclic.add(node.getKey());
        }
        assertTrue("packages in a dependency cycle: " + cyclic, cyclic.isEmpty());
    }

    @Test public void remoteContractsDoNotDependOnPresentationOrServerCode() {
        for (String contract : new String[]{ROOT + ".rmi.interfaces", ROOT + ".rmi.dto"}) {
            ArrayList<String> uses = edges(contract);
            assertFalse(contract + " must not use the GUI", uses.contains(ROOT + ".gui"));
            assertFalse(contract + " must not use the server package", uses.contains(ROOT + ".rmi"));
            assertFalse(contract + " must not use the client package", uses.contains(ROOT + ".rmi.client"));
        }
    }

    @Test public void guiTalksToTheServerOnlyThroughClientsAndContracts() {
        assertFalse("gui must not use the server package (rmi)", edges(ROOT + ".gui").contains(ROOT + ".rmi"));
        assertFalse("the server must not use the GUI", edges(ROOT + ".rmi").contains(ROOT + ".gui"));
    }

    @Test public void eventPackageDependsOnItsOwnAbstractionsNotOnBookingOrStaff() {
        ArrayList<String> uses = edges(ROOT + ".event");
        assertFalse(uses.contains(ROOT + ".booking"));
        assertFalse(uses.contains(ROOT + ".staff"));
    }

    @Test public void domainPackagesDoNotDependOnAnalyticsOrPayment() {
        for (String p : new String[]{"auth", "db", "checkin", "booking", "audit"}) {
            ArrayList<String> uses = edges(ROOT + "." + p);
            assertFalse(p + " -> analytics", uses.contains(ROOT + ".analytics"));
            assertFalse(p + " -> payment", uses.contains(ROOT + ".payment"));
        }
    }
}
