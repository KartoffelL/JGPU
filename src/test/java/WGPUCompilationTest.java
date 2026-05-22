import io.github.kartoffell.Main;
import io.github.kartoffell.vulkangen.VkXML;
import org.junit.jupiter.api.Test;

public class WGPUCompilationTest {

    private static final String winPath = "C:\\Program Files\\Microsoft Visual Studio\\18\\Community\\VC\\Auxiliary\\Build\\vcvarsamd64_x86.bat";

    @Test
    void testWGPU() throws Exception {
        IO.println("Running WGPU test...");
        var clangArgs = "-include src/test/resources/webgpu.h ";
        (new Main()).main(new String[] {"-i", "src/test/resources/wgpu.h", "-l", "WGPU", "-o", "generatedlibs/wgpu.jar", "-wp", '"'+winPath+'"',  "-D", '"'+clangArgs+'"'});
    }

    @Test
    void testGLFW() throws Exception {
        IO.println("Running GLFW Native test...");
        var clangArgs = "-D GLFW_EXPOSE_NATIVE_WIN32 -D GLFW_EXPOSE_NATIVE_COCOA -D GLFW_EXPOSE_NATIVE_X11 -D GLFW_EXPOSE_NATIVE_WAYLAND " +
                "-D GLFW_NATIVE_INCLUDE_NONE " +
                "-DHWND=void* -DCGDirectDisplayID=uint32_t -Did=void* -DDisplay=void* -DRRCrtc=void* -DRROutput=void* -DRROutput=void* -DWindow=void* " +
                "-include src/test/resources/glfw3.h ";
        (new Main()).main(new String[] {"-i", "src/test/resources/glfw3native.h", "-l", "GLFW", "-o", "generatedlibs/glfw.jar", "-D", '"'+clangArgs+'"', "-wp", '"'+winPath+'"'});
    }

    @Test
    void testImGui() throws Exception {
        IO.println("Running ImGui test...");
        var clangArgs = "";
        (new Main()).main(new String[] {"-i", "src/test/resources/imgui/dcimgui.h", "-l", "ImGui", "-o", "generatedlibs/imgui.jar", "-wp", '"'+winPath+'"',  "-D", '"'+clangArgs+'"'});
    }

    @Test
    void testVulkanVulkan() throws Exception {
        IO.println("Running VulkanVulkan test...");
        (new io.github.kartoffell.vulkangen.Main()).main(new String[] { "-o", "generatedlibs/vulkan.jar"});
//        VK13.vkCreateInstance();
    }


    @Test
    void testVulkan() throws Exception {
        IO.println("Running Vulkan test...");
        (new Main()).main(new String[] {"-i", "src/test/resources/vulkan/vulkan.h", "-l", "Vulkan", "-o", "generatedlibs/vulkan.jar", "-wp", '"'+winPath+'"'});
    }

}
