# Reproducing the metrics

These are measurement tools only. They are not part of the application and are not compiled into it. Run every command from the `EventMangementSystem` folder with JDK 24 on the PATH (`jdeps` is in `C:\Program Files\Java\jdk-24\bin`).

```powershell
# 1. compile the production classes of the version you want to measure
javac -nowarn -encoding UTF-8 -d out/classes -cp "lib/*" (Get-ChildItem -Recurse src -Filter *.java).FullName

# 2. JDepend 2.10
java -cp SoftwareMetrics/jdepend-2.10.jar jdepend.textui.JDepend -file jdepend.txt out/classes

# 3. CK metrics (CKJM rules, validated against the CKJM Extended baseline)
javac -d out/tools SoftwareMetrics/tools/CkCalculator.java SoftwareMetrics/tools/MoodCalculator.java
java -cp "out/tools;lib/*" CkCalculator out/classes ck.txt

# 4. MOOD (independent, documented formulas)
jdeps -verbose:class -filter:none out/classes > jdeps.txt
java -cp "out/tools;lib/*" MoodCalculator out/classes jdeps.txt mood.csv after
```

* `ck_validation_against_baseline.csv` compares `CkCalculator` on the baseline classes with the original CKJM Extended output: 4,643 of 4,644 values are identical.
* `java -Dck.compat=false ... CkCalculator` turns off the replicated CKJM/BCEL artefact, i.e. stops counting invokedynamic call-site names as coupled classes.
