# Flashback compile dependency

The NeoForge branch compiles against Connector's Mojang-mapped copy of
Flashback 0.39.10. Run Flashback through Sinytra Connector once, then copy:

    <instance>/.cache/connector/Flashback-0.39.10-for-MC1.21.1_mapped_moj_1.21.1.jar

to this directory. The jar is ignored by Git and is never bundled into
Flashback UI Studio.

You can also keep the jar elsewhere and build with:

    .\gradlew.bat build -PflashbackMappedJar="C:\path\to\Flashback-0.39.10-for-MC1.21.1_mapped_moj_1.21.1.jar"
