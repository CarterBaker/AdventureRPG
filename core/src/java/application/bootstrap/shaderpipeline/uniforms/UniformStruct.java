package application.bootstrap.shaderpipeline.uniforms;

import engine.root.EngineSetting;
import engine.root.StructPackage;

public class UniformStruct<T> extends StructPackage {

    /*
     * Pairs a GL uniform location or UBO byte offset with its typed attribute.
     * A location of -1 means the driver removed the uniform as unused — push()
     * no-ops silently so shared include files never cause crashes on inactive
     * uniforms.
     */

    // Internal
    private final int uniformHandle;
    private final int offset;
    private final UniformAttributeStruct<T> attribute;

    // Constructor — standalone uniform \\

    public UniformStruct(int uniformHandle, UniformAttributeStruct<T> uniformAttributeStruct) {
        this(uniformHandle, 0, uniformAttributeStruct);
    }

    // Constructor — UBO uniform \\

    public UniformStruct(int uniformHandle, int offset, UniformAttributeStruct<T> uniformAttributeStruct) {

        this.uniformHandle = uniformHandle;
        this.offset = offset;
        this.attribute = uniformAttributeStruct;
    }

    // Utility \\

    public final void push() {

        if (uniformHandle == EngineSetting.GL_INVALID_LOCATION)
            return;

        attribute.push(uniformHandle);
    }

    public UniformStruct<T> clone() {
        return new UniformStruct<>(uniformHandle, offset, attribute.clone());
    }

    // Accessible \\

    public int getUniformHandle() {
        return uniformHandle;
    }

    public int getOffset() {
        return offset;
    }

    public UniformAttributeStruct<T> attribute() {
        return attribute;
    }
}