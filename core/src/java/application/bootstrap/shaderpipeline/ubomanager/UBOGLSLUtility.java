package application.bootstrap.shaderpipeline.ubomanager;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;

import engine.root.EngineContext;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.memory.BufferUtility;

class UBOGLSLUtility extends EngineUtility {

    /*
     * GL30 wrapper for all UBO operations — creation, allocation, binding,
     * upload, and deletion. Single GL entry point for the UBO system.
     * Package-private and stateless.
     */

    // UBO Creation \\

    static int createUniformBuffer() {
        return EngineContext.gl30.glGenBuffer();
    }

    static void allocateUniformBuffer(int buffer, int sizeBytes) {

        EngineContext.gl30.glBindBuffer(EngineSetting.GL_UNIFORM_BUFFER, buffer);
        EngineContext.gl30.glBufferData(EngineSetting.GL_UNIFORM_BUFFER, sizeBytes, null,
                EngineSetting.GL_DYNAMIC_DRAW);
        EngineContext.gl30.glBindBuffer(EngineSetting.GL_UNIFORM_BUFFER, 0);
    }

    static void bindUniformBufferBase(int buffer, int bindingPoint) {
        EngineContext.gl30.glBindBufferBase(EngineSetting.GL_UNIFORM_BUFFER, bindingPoint, buffer);
    }

    // UBO Upload \\

    static void updateUniformBuffer(int buffer, int offset, ByteBuffer data) {

        EngineContext.gl30.glBindBuffer(EngineSetting.GL_UNIFORM_BUFFER, buffer);
        EngineContext.gl30.glBufferSubData(EngineSetting.GL_UNIFORM_BUFFER, offset, data.remaining(), data);
        EngineContext.gl30.glBindBuffer(EngineSetting.GL_UNIFORM_BUFFER, 0);
    }

    // UBO Deletion \\

    static void deleteUniformBuffer(int buffer) {

        IntBuffer buf = BufferUtility.newIntBuffer(1);

        buf.put(buffer).flip();
        EngineContext.gl30.glDeleteBuffers(1, buf);
    }
}
