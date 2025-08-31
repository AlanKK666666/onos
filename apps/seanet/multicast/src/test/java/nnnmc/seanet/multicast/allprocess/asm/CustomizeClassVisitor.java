package nnnmc.seanet.multicast.allprocess.asm;

import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public class CustomizeClassVisitor extends ClassVisitor {
    private final List<Method> methods = new ArrayList<>();

    private final Class<? extends Annotation> annotationClass;
    // private String targetAnnotation;
    private Class<?> targetClass;

    private String attributeName;
    private Class attributeType;
    private final List attributeValues = new ArrayList<>();

    private final AtomicBoolean VISIT_METHOD = new AtomicBoolean(false);
    private final AtomicBoolean VISIT_ANNOTATION = new AtomicBoolean(false);

    class MethodAnnotationScanner extends MethodVisitor {
        private final String methodName;

        public MethodAnnotationScanner(MethodVisitor mv, String methodName) {
            super(Opcodes.ASM9, mv);
            this.methodName = methodName;
        }

        @Override
        public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
            // if (descriptor.equals(targetAnnotation)) {
            if (Type.getType(descriptor).getClassName().equals(annotationClass.getName())) {
                Arrays.stream(targetClass.getDeclaredMethods())
                        .filter(method1 -> method1.getName().equals(methodName))
                        .forEach(methods::add);
            }
            return super.visitAnnotation(descriptor, visible);
        }
    }

    class MyAnnotationVisitor<T> extends AnnotationVisitor {
        private final String attributeName;
        private final Class<T> attributeType;
        private T attributeValue;

        public MyAnnotationVisitor(String attributeName, Class<T> attributeType) {
            super(Opcodes.ASM9);
            this.attributeName = attributeName;
            this.attributeType = attributeType;
        }

        @Override
        public void visit(String name, Object value) {
            if (attributeName.equals(name) &&  attributeType.isInstance(value)) {
                attributeValue = (T) value;
            }
            super.visit(name, value);
        }

        @Override
        public AnnotationVisitor visitArray(String name) {
            if (attributeName.equals(name)) {
                return new ArrayElementVisitor(attributeType);
            }
            return super.visitArray(name);
        }

        @Override
        public void visitEnd() {
            if (attributeValue != null) {
                attributeValues.add(attributeValue);
            }
            super.visitEnd();
        }

        class ArrayElementVisitor extends AnnotationVisitor {
            private final Class<T> elementType;

            public ArrayElementVisitor(Class<T> elementType) {
                super(Opcodes.ASM9);
                this.elementType = elementType;
            }

            @Override
            public void visit(String name, Object value) {
                if (elementType.isInstance(value)) {
                    attributeValues.add((T) value);
                }
                super.visit(name, value);
            }
        }
    }


    public CustomizeClassVisitor(Class<? extends Annotation> annotationClass, Class<?> targetClass) {
        super(Opcodes.ASM9);
        this.VISIT_METHOD.set(true);
        this.annotationClass = annotationClass;
        // this.targetAnnotation = "L" + annotationClass.getName().replace('.', '/') + ";";
        this.targetClass = targetClass;
    }

    public <T> CustomizeClassVisitor(Class<? extends Annotation> annotationClass, String attributeName, Class<T> attributeType) {
        super(Opcodes.ASM9);
        this.VISIT_ANNOTATION.set(true);
        this.annotationClass = annotationClass;
        this.attributeName = attributeName;
        this.attributeType = attributeType;
    }

    @Override
    public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
        MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
        if (this.VISIT_METHOD.get()) {
            return new MethodAnnotationScanner(mv, name);
        }
        return mv;
    }

    @Override
    public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
        if (this.VISIT_ANNOTATION.get()
                && Type.getType(descriptor).getClassName().equals(annotationClass.getName())) {
            return new MyAnnotationVisitor(attributeName, attributeType);
        }
        return super.visitAnnotation(descriptor, visible);
    }

    public List<Method> getMethods() {
        return methods;
    }

    public <T> List<T> getAttributeValues() {
        return attributeValues;
    }
}
