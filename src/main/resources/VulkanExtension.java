package io.github.kartoffell.klvulkan;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Classes annotated with this usually implement either {@link DeviceExtension} or {@link InstanceExtension}. This Annotation simply specifies the vulkan name string of the extension.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface VulkanExtension {

    String extensionName();

}
