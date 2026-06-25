package io.github.kartoffell;

import antlr.CLexer;
import antlr.CLexerBase;
import antlr.CParser;
import antlr.CParserBaseListener;
import io.github.kartoffell.objs.JavaClass;
import org.antlr.v4.runtime.*;
import org.antlr.v4.runtime.tree.*;
import org.apache.commons.cli.*;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import javax.annotation.processing.Generated;
import javax.swing.*;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import java.io.*;
import java.lang.annotation.*;
import java.net.Socket;
import java.net.SocketImplFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.Provider;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

//TIP To <b>Run</b> code, press <shortcut actionId="Run"/> or
// click the <icon src="AllIcons.Actions.Execute"/> icon in the gutter.
public class Main {


    public static String sharedPacket = "io.github.kartoffell";

    public String rootInput;
    public String preFix = "";
    public String libName;
    public String output = "output.jar";
    public String output_sources = "output-sources.jar";
    public String output_javadoc = "output-javadoc.jar";
    public String output_pom = "output.pom";
    public String inputPomData = null;
    public Extractor extractor = new Extractor();


    public void main(String[] args) throws IOException, ParseException { //Build java bindings for webGPU! Automated from https://github.com/gfx-rs/wgpu-native
        IO.println("Java library generation tool for c-headers.");
        IO.println("Please let all headerfiles that should be not excluded be in a directory, that being the direct parent of the input file.");
        IO.println("Clang is required");
        Options options = null;
        try {
            options = new Options();

            Option inputOption = Option.builder("i")
                    .longOpt("input")
                    .argName("Input")
                    .desc("The input file")
                    .hasArg(true)
                    .numberOfArgs(1)
                    .required(true)
                    .build();
            Option outputOption = Option.builder("o")
                    .longOpt("output")
                    .argName("Output")
                    .desc("The output file")
                    .hasArg(true)
                    .numberOfArgs(1)
                    .required(false)
                    .build();
            Option soutputOption = Option.builder("so")
                    .longOpt("soutput")
                    .argName("Source output")
                    .desc("The output file (for source)")
                    .hasArg(true)
                    .numberOfArgs(1)
                    .required(false)
                    .build();
            Option outputjavadoc = Option.builder("jo")
                    .longOpt("joutput")
                    .argName("Javadoc output")
                    .desc("The output file (for javadoc)")
                    .hasArg(true)
                    .numberOfArgs(1)
                    .required(false)
                    .build();
            Option inputPom = Option.builder("pom")
                    .longOpt("pom")
                    .argName("Pom File input")
                    .desc("The POM file of this project")
                    .hasArg(true)
                    .numberOfArgs(1)
                    .required(false)
                    .build();
            Option prefixOption = Option.builder("p")
                    .longOpt("prefix")
                    .argName("Prefix")
                    .desc("Prefix-filter")
                    .hasArg(true)
                    .numberOfArgs(1)
                    .required(false)
                    .build();
            Option libNameOption = Option.builder("l")
                    .longOpt("libname")
                    .argName("Library Name")
                    .desc("Name of the library")
                    .hasArg(true)
                    .numberOfArgs(1)
                    .required(true)
                    .build();
            Option IOption = Option.builder("D")
                    .longOpt("D")
                    .argName("Preprocessor Macros")
                    .desc("Define some argument(s) that should be redirected to the preprocessor. eg: -D \"-output someFile\"")
                    .hasArg(true)
                    .numberOfArgs(1)
                    .required(false)
                    .build();
            Option noOption = Option.builder("np")
                    .longOpt("noPre")
                    .argName("No Preprocessor")
                    .desc("If set, no preprocessor will be used.")
                    .hasArg(false)
                    .numberOfArgs(0)
                    .required(false)
                    .build();

            Option winPath = Option.builder("wp")
                    .longOpt("winPath")
                    .argName("Windows VS path")
                    .desc("Sets the path to the windows vcvarsamd64_x86.bat, if on windows")
                    .hasArg(true)
                    .numberOfArgs(1)
                    .required(false)
                    .build();

            options.addOption(inputOption)
                    .addOption(outputOption)
                    .addOption(soutputOption)
                    .addOption(outputjavadoc)
                    .addOption(inputPom)
                    .addOption(prefixOption)
                    .addOption(libNameOption)
                    .addOption(noOption)
                    .addOption(winPath)
                    .addOption(IOption);
            CommandLineParser commandLineParser = new DefaultParser();

            CommandLine commandLine = commandLineParser.parse(options, args);

            rootInput = commandLine.getOptionValue(inputOption);
            libName = commandLine.getOptionValue(libNameOption);
            if (commandLine.hasOption(outputOption)) {
                var s = commandLine.getOptionValue(outputOption);
                var i = s.lastIndexOf('.');
                String name = null, suffix = null;
                if(i != -1){
                    name = s.substring(0, i);
                    suffix = s.substring(i);
                } else {
                    name = s;
                    suffix = ".jar";
                }
                output = s;
                output_sources = name + "-sources" + suffix;
            }
            if (commandLine.hasOption(soutputOption))
                output_sources = commandLine.getOptionValue(soutputOption);
            if (commandLine.hasOption(outputjavadoc))
                output_javadoc = commandLine.getOptionValue(outputjavadoc);
            if(commandLine.hasOption(inputPom))
                inputPomData = Files.readString(Path.of(commandLine.getOptionValue(inputPom)));
            if (commandLine.hasOption(prefixOption))
                preFix = commandLine.getOptionValue(prefixOption);
            if(commandLine.hasOption(winPath))
                CLexerBase.WIN_VARS_ALL = commandLine.getOptionValue(winPath);
            if(commandLine.hasOption(IOption)) CLexerBase.ppOptions.addAll(Arrays.asList(commandLine.getOptionValues(IOption)));
            CLexerBase.usePreprocessor = !commandLine.hasOption(noOption);

        } catch (ParseException e) {
            HelpFormatter helpFormatter = new HelpFormatter();
            System.err.println(e.getMessage());

            helpFormatter.printHelp("<> -i inputFile -l libraryname", options);
            return;
        }
        Path fileOfHeader = new File(rootInput).toPath().toAbsolutePath();
        IO.println(String.format("Parse root at %s!", fileOfHeader));
        IO.println(CLexerBase.usePreprocessor?"Clang will be used.":"No preprocessor will be used.");
        IO.println("Passed preprocessor args: " + CLexerBase.ppOptions);
        if (Files.notExists(fileOfHeader)) {
            IO.println("Root file not found! " + fileOfHeader);
            System.exit(-1);
        }
        if (!Files.isRegularFile(fileOfHeader)) {
            IO.println("Root file not regular! " + fileOfHeader);
            System.exit(-2);
        }
        parse(fileOfHeader);

    }


    public void parse(Path fil) throws IOException {
        if(Files.notExists(fil)) {
            IO.println(String.format("file %s not found!", fil));
            System.exit(-1);
        }
        if(!Files.isRegularFile(fil)) {
            IO.println(String.format("Root %s file not regular!", fil));
            System.exit(-2);
        }
        var src = CharStreams.fromPath(fil);
        var lexer = new CLexer(src);
        var cts = new CommonTokenStream(lexer);

        var parser = new CParser(cts);
        parser.addErrorListener(new ConsoleErrorListener());
        var tree = parser.translationUnit();

        var sourceOrigins = new ArrayList<Map.Entry<Integer, String>>();
        Map.Entry<Integer, String> current = null;
        var macros = new ArrayList<Map.Entry<String, String>>();
        Pattern pt = Pattern.compile("\"(.*)\"");
        for (Token t : cts.getTokens()) {
            if(t.getText().startsWith("#")) {
                if(t.getText().startsWith("#define")) {
                    if(!isFilePartOf(current.getValue()))
                        continue;
                    var d = t.getText().split("\\s+", 3);
                    if(d.length == 2) {
//                        IO.println("WARNING: macro with no value at line " + t.getLine() + " ("+d[1]+")");
                    }else if(d.length <= 1) {
//                        IO.println("WARNING: empty macro at line " + t.getLine());
                    }else if(d[2].isBlank()) {
//                        IO.println("WARNING: macro with no value at line " + t.getLine() + " ("+d[1]+")");
                    }else {
                        macros.add(Map.entry(d[1].trim(), d[2].trim()));
                    }
                }
                else {
                    try {
                        var txt = t.getText();
                        var mtc = pt.matcher(txt);
                        mtc.find();
                        var group = mtc.group(1);
                        sourceOrigins.add(current = Map.entry(t.getTokenIndex(), group));
                    } catch (Exception e) {
                        //                    IO.println("Failed to parse clang line marker: " + t.getText());
                        //                    e.printStackTrace();
                    }
                }
            }
        }

        List<JavaClass<?>> files = new ArrayList<>();


        { //Extracting and converting to java source files
            extractor.extract(tree, files, cts, sourceOrigins, preFix, libName, macros);
        }
        IO.println("Generated " + files.size() + " files!");
        List<String> packages = new ArrayList<>();
        packages.add(sharedPacket+"."+libName+".*");
        for(var f : files) {
            var p = f.getBody().getPacket()+".*";
            if(!packages.contains(p))
                packages.add(p);
        }
        packages.add("java.lang.foreign.*");
        packages.add("java.lang.invoke.*");
        packages.add("java.util.function.*");
        packages.add("java.nio.file.*");
        packages.add("java.io.*");

        files.forEach((a)->{
            if(a.getBody().getPacket() == null)
                throw new IllegalStateException("Top level java class has to define packet! " + a);
            try {
                File f = new File("generated/"+libName+"/"+a.getBody().getPacket().replace('.', '/')+"/"+ a.getBody().getName()+".java").getAbsoluteFile();
                f.getParentFile().mkdirs();
                f.createNewFile();
                WhitespacedPrintWriter pw = new WhitespacedPrintWriter(new PrintWriter(new FileWriter(f)));
                a.write(pw, packages);
                pw.close();
            } catch(Exception e) {
//                throw new RuntimeException(e);
                IO.println("Failed writing " + a);
                e.printStackTrace();
            }
        });

        //Compilation

        {
            IO.println("compiling...");
            Path srcDir = new File("generated/"+libName).getAbsoluteFile().toPath();   // input sources
            Path outDir = new File("generated-out/"+libName).getAbsoluteFile().toPath();   // compiled classes

            Files.createDirectories(outDir);

            // 1. Compile
            compileAll(srcDir, outDir, List.of());
            IO.println("compiled!");
            // 2. Create class JAR
            createJar(output, outDir);

            // 3. Create sources JAR
            createJar(output_sources, srcDir);

        }
        IO.println("finished!");


    }

    // ------------------ COMPILATION ------------------

    protected static void compileAll(Path srcDir, Path outDir, List<Path> classpaths) throws IOException {
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) {
            throw new IllegalStateException("No compiler available (are you using a JRE instead of a JDK?)");
        }

        List<File> sourceFiles = new ArrayList<>();

        try (var stream = Files.walk(srcDir)) {
            stream.filter(p -> p.toString().endsWith(".java"))
                    .forEach(p -> sourceFiles.add(p.toFile()));
        }

        StandardJavaFileManager fileManager =
                compiler.getStandardFileManager(null, null, null);

        Iterable<? extends JavaFileObject> units =
                fileManager.getJavaFileObjectsFromFiles(sourceFiles);

        List<String> options = new ArrayList<>(List.of(
                "-d", outDir.toString(), // output dir
                "-g"                    // debug info (good for sources)
        ));
        options.addAll(Arrays.asList("-classpath", String.join(";", classpaths.stream().map(Path::toString).toList())));
        IO.println("Compiling via options: " + options);
        boolean success = compiler.getTask(
                null,
                fileManager,
                null,
                options,
                null,
                units
        ).call();

        fileManager.close();

        if (!success) {
            throw new RuntimeException("Compilation failed");
        }
    }

    protected void generateJavaDoc(Path srcDir, Path outDir, String base, List<Path> classpaths) throws IOException {
        Process process = new ProcessBuilder()
                .command(
                        System.getProperty("java.home") + "/bin/javadoc",
                        "-d", outDir.toString(),
                        "-sourcepath", srcDir.toString(),
                        "-classpath", String.join(";", classpaths.stream().map(Path::toString).toList()),
                        "-tag", "apiNote:a:API Note:",
                        "-tag", "implSpec:a:Implementation Requirements:",
                        "-tag", "implNote:a:Implementation Note:",
                        "-subpackages", base
                )
//                .inheritIO()
                .start();
        try {
            final var input = process.getInputStream();
            final var error = process.getErrorStream();
            while(!process.waitFor(Duration.ofMillis(1000))) {
                IO.println("Waiting for process " + process);
                if(input.available() > 0)
                    System.out.writeBytes(input.readNBytes(input.available()));
                if(error.available() > 0)
                    System.err.writeBytes(error.readNBytes(error.available()));
            }
        } catch (InterruptedException e) {
            throw new IOException(e);
        }
    }

    // ------------------ JAR CREATION ------------------

    protected void createJar(String jarName, Path root) throws IOException {
        {
            new File(jarName).getParentFile().mkdirs();
        }
        try (JarOutputStream jar =
                     new JarOutputStream(new FileOutputStream(jarName))) {

            Files.walk(root).forEach(path -> {
                try {
                    if (Files.isDirectory(path)) return;

                    String entryName = root.relativize(path)
                            .toString()
                            .replace("\\", "/");

                    JarEntry entry = new JarEntry(entryName);
                    jar.putNextEntry(entry);

                    Files.copy(path, jar);
                    jar.closeEntry();

                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            });
        }
    }
    public static void createSign(String...files) throws IOException {
//        JPanel panel = new JPanel();
//        JLabel label = new JLabel("Enter the gpg passphrase:");
//        JPasswordField pass = new JPasswordField(10);
//        panel.add(label);
//        panel.add(pass);
//        String[] options = new String[]{"OK", "Cancel"};
//        int option = JOptionPane.showOptionDialog(null, panel, "Gpg Passphrase Input",
//                JOptionPane.NO_OPTION, JOptionPane.PLAIN_MESSAGE,
//                null, options, options[0]);
        List<Process> prc = new ArrayList<>();
        for(var file : files) {
            final var command = new ArrayList<String>();
            command.add("gpg");
//            if(option == 0) {
//                command.add("--passphrase");
//                command.add(new String(pass.getPassword()));
//            }
            command.add("--batch");
            command.add("--yes");
            command.add("-ab");
            command.add(file);
            prc.add(new ProcessBuilder()
                    .command(command)
                    .inheritIO()
                    .start());
        }
        try {
            while(!prc.isEmpty()) {
                for (var process : prc) {
                    final var input = process.getInputStream();
                    final var error = process.getErrorStream();
                    if (!process.waitFor(Duration.ofMillis(1000))) {
                        IO.println("Waiting for process " + process);
                        if (input.available() > 0)
                            System.out.writeBytes(input.readNBytes(input.available()));
                        if (error.available() > 0)
                            System.err.writeBytes(error.readNBytes(error.available()));
                    }
                }
                prc.removeIf(Predicate.not(Process::isAlive));
            }
        } catch (InterruptedException e) {
            throw new IOException(e);
        }
    }
    public static void createCheckSums(File file, String algo) {
        try {
            MessageDigest md = MessageDigest.getInstance(algo);
            final var digest = md.digest(Files.readAllBytes(file.toPath()));
            final var nw = new File(file.getAbsolutePath()+"."+algo.toLowerCase());
            nw.createNewFile();
            Files.write(nw.toPath(), bytesToHex(digest).getBytes());
        } catch (NoSuchAlgorithmException | IOException e) {
            throw new RuntimeException(e);
        }
    }
    private static final char[] HEX_ARRAY = "0123456789ABCDEF".toCharArray();
    public static String bytesToHex(byte[] bytes) {
        char[] hexChars = new char[bytes.length * 2];
        for (int j = 0; j < bytes.length; j++) {
            int v = bytes[j] & 0xFF;
            hexChars[j * 2] = HEX_ARRAY[v >>> 4];
            hexChars[j * 2 + 1] = HEX_ARRAY[v & 0x0F];
        }
        return new String(hexChars);
    }


    public static boolean isFilePartOf(String path) {
        if(path.equalsIgnoreCase("stdin.c"))
            return true;
        return path.startsWith(".\\\\");
    }




}
