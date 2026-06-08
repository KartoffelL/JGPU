package io.github.kartoffell.vulkangen;

import antlr.CLexerBase;
import io.github.kartoffell.NameableWritable;
import io.github.kartoffell.WhitespacedPrintWriter;
import io.github.kartoffell.objs.ClassFile;
import io.github.kartoffell.objs.JavaClass;
import org.apache.commons.cli.*;
import org.jspecify.annotations.Nullable;
import org.lwjgl.vulkan.VkInstanceCreateInfo;
import org.xml.sax.SAXException;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.*;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public class Main extends io.github.kartoffell.Main {

    public String LWJGL_VULKAN_JAR = "https://build.lwjgl.org/release/latest/bin/lwjgl-vulkan/lwjgl-vulkan.jar";
    public String LWJGL_JAR = "https://build.lwjgl.org/release/latest/bin/lwjgl/lwjgl.jar";

    public static String LIBRARY_NAME = "KLVulkan";

    public static String copyright = String.format("""
            Copyright %s %s
            
            Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the “Software”), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:
            
            The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.
            
            THE SOFTWARE IS PROVIDED “AS IS”, WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.""",
            Calendar.getInstance().get(Calendar.YEAR), "Kareem Athamneh");

//    public Extractor extractor = new Extractor();


    private File VULK, VULK2;
    public void main(String[] args) throws IOException, ParseException { //Build java bindings for webGPU! Automated from https://github.com/gfx-rs/wgpu-native

        IO.println("Java library generation tool for vulkan");
        IO.println("Automatically downloads the latest vulkan spec and generates libraries. This assumes LWJGL as backend");
        Options options = null;
        try {
            options = new Options();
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

            Option specURL = Option.builder("surl")
                    .longOpt("specurl")
                    .argName("Specification URL download path")
                    .desc("Sets the URL of a specification xml")
                    .hasArg(true)
                    .numberOfArgs(1)
                    .required(false)
                    .build();
            Option vulkURL = Option.builder("vurl")
                    .longOpt("lwjglvulkanurl")
                    .argName("URL of the LWJGL vulkan artifact")
                    .desc("Sets the URL of a lwjgl vulkan api")
                    .hasArg(true)
                    .numberOfArgs(1)
                    .required(false)
                    .build();

            options.addOption(outputOption)
                    .addOption(soutputOption)
                    .addOption(vulkURL)
                    .addOption(specURL);
            CommandLineParser commandLineParser = new DefaultParser();

            CommandLine commandLine = commandLineParser.parse(options, args);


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
            if(commandLine.hasOption(specURL))
                io.github.kartoffell.vulkangen.VkXML.VULKAN_API_SPEC = commandLine.getOptionValue(specURL);
            if(commandLine.hasOption(vulkURL))
                LWJGL_VULKAN_JAR = commandLine.getOptionValue(vulkURL);
            this.libName = "KLVulkan";

        } catch (ParseException e) {
            HelpFormatter helpFormatter = new HelpFormatter();
            System.err.println(e.getMessage());

            helpFormatter.printHelp("<> -i inputFile -l libraryname", options);
            return;
        }

        {
            File f = new File("./lwjgl-vk.jar");
            if(!f.exists()) {
                f.createNewFile();
                try(var fos = new FileOutputStream(f); var dstr = new URI(LWJGL_VULKAN_JAR).toURL().openStream()) {
                    dstr.transferTo(fos);
                } catch (URISyntaxException e) {
                    throw new RuntimeException(e);
                }
                IO.println("Downloaded lwjgl vulkan jar from " + LWJGL_VULKAN_JAR);
            }
            VULK = f;
        }
        {
            File f = new File("./lwjgl.jar");
            if(!f.exists()) {
                f.createNewFile();
                try(var fos = new FileOutputStream(f); var dstr = new URI(LWJGL_JAR).toURL().openStream()) {
                    dstr.transferTo(fos);
                } catch (URISyntaxException e) {
                    throw new RuntimeException(e);
                }
                IO.println("Downloaded lwjgl jar from " + LWJGL_JAR);
            }
            VULK2 = f;
        }
        var xml = new VkXML();
        parse(xml);

    }


    public void parse(VkXML xml) throws IOException {
        List<JavaClass<?>> files = new ArrayList<>();
        Extractor3.extract(xml.getRegistry(), files);
        IO.println("Generated " + files.size() + " files!");
        List<String> packages = new ArrayList<>();
        packages.add(Main.sharedPacket+"."+LIBRARY_NAME+".*");
        for(var f : files) {
            var p = f.getBody().getPacket()+".*";
            if(!packages.contains(p))
                packages.add(p);
            f.setCopyright(copyright);
        }
        packages.add("java.lang.foreign.*");
        packages.add("java.lang.invoke.*");
        packages.add("java.util.function.*");
        packages.add("java.nio.file.*");
        packages.add("java.io.*");
        packages.add("org.jspecify.annotations.*");
        packages.add("org.lwjgl.system.*");
        packages.add("java.nio.*");
        packages.add("java.util.*");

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
            try {
                compileAll(srcDir, outDir, List.of(VULK.toPath(), VULK2.toPath(), Path.of(Nullable.class.getProtectionDomain().getCodeSource().getLocation().toURI())));
            } catch (URISyntaxException e) {
                throw new RuntimeException(e);
            }
            IO.println("compiled!");
            // 2. Create class JAR
            createJar(output, outDir);

            // 3. Create sources JAR
            createJar(output_sources, srcDir);

        }
        IO.println("finished!");
    }
}
