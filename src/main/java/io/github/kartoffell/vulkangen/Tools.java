package io.github.kartoffell.vulkangen;

import org.w3c.dom.Element;
import org.w3c.dom.Node;

import java.util.Arrays;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class Tools {

    static Element traverse(Element e, String s) {
        return traverse(e, s.split("/"), 0);
    }

    static Element traverse(Element e, String[] path, int indx) {
        var ee = e.getChildNodes();
        int i;
        for(i = 0; i < ee.getLength(); i++) {
            var itm = ee.item(i);
            if(itm instanceof Element el) {
                if (el.getTagName().contentEquals(path[indx])) {
                    if (indx == path.length - 1)
                        return el;
                    else
                        return traverse(el, path, indx + 1);
                }
            }
        }
        throw new IllegalStateException(String.format("Tag '%s' not found in '%s'! Available: %s", path[indx], indx>0?path[indx-1]:e.getTagName(), childrenStrig(e)));
    }
    static Element traverseOptional(Element e, String s) {
        return traverseOptional(e, s.split("/"), 0);
    }

    static Element traverseOptional(Element e, String[] path, int indx) {
        var ee = e.getChildNodes();
        int i;
        for(i = 0; i < ee.getLength(); i++) {
            var itm = ee.item(i);
            if(itm instanceof Element el) {
                if (el.getTagName().contentEquals(path[indx])) {
                    if (indx == path.length - 1)
                        return el;
                    else
                        return traverse(el, path, indx + 1);
                }
            }
        }
        return null;
    }

    static void forEveryChildElement(Node node, Consumer<Element> children) {
        var lst = node.getChildNodes();
        for(int i = 0; i < lst.getLength(); i++) {
            var itm = lst.item(i);
            if(itm instanceof Element element) {
                try{
                    children.accept(element);
                } catch(RuntimeException e){
                    throw new RuntimeException(String.format("Exception @ iteration %s (%s)", i, childrenStrig(element)), e);
                }
            }
        }
    }

    static void forEveryChildElement(Node node, Consumer<Element> children, String tag) {
        var lst = node.getChildNodes();
        for(int i = 0; i < lst.getLength(); i++) {
            var itm = lst.item(i);
            if(itm instanceof Element element) {
                if(element.getTagName().contentEquals(tag))
                    try{
                        children.accept(element);
                    } catch(RuntimeException e){
                        throw new RuntimeException(String.format("Exception @ iteration %s (%s)", i, childrenStrig(element)), e);
                    }
            }
        }
    }

    static String requireAttr(Element node, String attr) {
        if(!node.hasAttribute(attr))
            throw new IllegalStateException(String.format("Element %s requires attribute %s!", childrenStrig(node), attr));
        return node.getAttribute(attr);
    }

    static String childrenStrig(Element e){
        var c = e.getChildNodes();
        Node[] nodes = new Node[c.getLength()];
        for(int i = 0; i < c.getLength(); i++)
            nodes[i] = c.item(i);
        return String.format("<%1$s>%2$s</%1$s>", e.getTagName(), Stream.of(nodes).map((a)->{
            if(a instanceof Element ee)
                return childrenStrig(ee);
            return a.getTextContent();
        }).collect(Collectors.joining()));
    }

    static String getTextContentWith(Element element, String...allowedTags) {
        StringBuilder sb = new StringBuilder();
        var c = element.getChildNodes();
        for (int i = 0; i < c.getLength(); i++) {
            var d = c.item(i);
            if(d instanceof Element el) {
                for (var de : allowedTags)
                    if (de.equals(el.getTagName()))
                        sb.append(el.getTextContent());
//                sb.append(d.getTextContent()).append(""+d.getNodeType()).append(el.getTagName()).append("    \"\"");
            } else sb.append(d.getTextContent());
        }
        return sb.toString();
    }

}
