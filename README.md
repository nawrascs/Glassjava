# GlassJava (Phase II)

Requires JDK 17 or newer. Run from this folder.

    javac --release 17 -d out src/glassjava/*.java
    java -cp out glassjava.GlassJava tests/01_valid_if.txt
    java -cp out glassjava.TestRunner

NetBeans: New Project > Java with Ant > Java Project with Existing Sources,
add the `src` folder, and set the main class to `glassjava.GlassJava`.
Set the program argument to a .txt file (Properties > Run > Arguments).

Source code and documentation were prepared with AI assistance (Claude, Anthropic).
