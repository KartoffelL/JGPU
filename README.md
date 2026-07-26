This Repo contains a wild assortment of classes that, for example, generate the klvulkan bindings.
While this repo is not meant to be public, it still might be useful to some.

### KLVulkan

To build klvulkan, run 
``(new io.github.kartoffell.vulkangen.Main()).main(args)`` with appropiate arguments.
Note that the WGPUCompilationTest class (src/test/java/) implements "testVulkanVulkan", which runs the test.
Also note that, as part of the packing, "gpg" may be invoked.

Inside io.github.kartoffell.vulkangen.Main many static fields are defined that may be useful (eg. "pack" or "generateJavaDoc").
io.github.kartoffell.vulkangen.Extractor3.EXTERNAL_DEFINITIONS is a map to resolve specific external types (eg. DWORD) to common c-types.

When wanting to maintain, make sure to check and update all non-generated files (notably io/github/kartoffell/klvulkan/VK.java). You may also want to delete the vk.xml file to 
redownload it or update VkXML if any bugs appear.

A noteworthy goal is moving away from VkXML and implement it using a more official and optimal vk.xml parser.

### Files of interest

/io/github/kartoffell/
* **JavaTypeGenerator**: converts c-types to java-types
* **CTypeParser**: parses c-types
* **vulkangen/VkXML**: parses the vulkan registry xml
* **vulkangen/Extractor3**: generates java Bindings of Vulkan. Uses VkXML, CTypeParser, JavaTypeGenerator, ...



