/*
 * Copyright 2020 damios
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at:
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package lwjgl3;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.lang.management.ManagementFactory;

import org.lwjgl.system.macosx.LibC;
import org.lwjgl.system.macosx.ObjCRuntime;

import engine.root.EngineSetting;
import engine.root.EngineUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

import static org.lwjgl.system.JNI.invokePPP;
import static org.lwjgl.system.JNI.invokePPZ;
import static org.lwjgl.system.macosx.ObjCRuntime.objc_getClass;
import static org.lwjgl.system.macosx.ObjCRuntime.sel_getUid;

class StartupUtility extends EngineUtility {

    /*
     * Restarts the JVM with -XstartOnFirstThread when macOS runs the game off its first thread, which LWJGL's windows
     * need there, passing the restarted JVM's output through. Every launcher calls it first and stops when it has
     * restarted. Adapted from damios' StartupHelper under the Apache License 2.0 named above.
     */

    // Startup \\

    static boolean startNewJvmIfRequired() {

        if (!System.getProperty(EngineSetting.STARTUP_OS_NAME_PROPERTY).toLowerCase()
                .contains(EngineSetting.STARTUP_MAC_OS_NAME))
            return false;

        if (!System.getProperty(EngineSetting.STARTUP_NATIVE_IMAGE_PROPERTY, "").isEmpty())
            return false;

        if (isMainThread())
            return false;

        long pid = LibC.getpid();

        if (EngineSetting.STARTUP_FIRST_THREAD_ENV_VALUE.equals(
                System.getenv(EngineSetting.STARTUP_FIRST_THREAD_ENV_PREFIX + pid)))
            return false;

        if (EngineSetting.STARTUP_RESTARTED_VALUE.equals(
                System.getProperty(EngineSetting.STARTUP_RESTARTED_PROPERTY))) {
            errorLog("The JVM could not tell whether it was started with -XstartOnFirstThread");
            return false;
        }

        ObjectArrayList<String> jvmArguments = resolveJvmArguments(pid);

        if (jvmArguments == null)
            return false;

        restart(jvmArguments);

        return true;
    }

    private static boolean isMainThread() {

        long messageSend = ObjCRuntime.getLibrary().getFunctionAddress(EngineSetting.STARTUP_OBJC_MESSAGE_SEND);
        long threadClass = objc_getClass(EngineSetting.STARTUP_THREAD_CLASS);
        long currentThread = invokePPP(threadClass, sel_getUid(EngineSetting.STARTUP_CURRENT_THREAD_SELECTOR),
                messageSend);

        return invokePPZ(currentThread, sel_getUid(EngineSetting.STARTUP_IS_MAIN_THREAD_SELECTOR), messageSend);
    }

    private static ObjectArrayList<String> resolveJvmArguments(long pid) {

        File javaFile = new File(System.getProperty(EngineSetting.STARTUP_JAVA_HOME_PROPERTY),
                EngineSetting.STARTUP_JAVA_EXECUTABLE);

        if (!javaFile.exists()) {
            errorLog("No Java installation was found to restart with -XstartOnFirstThread: a bundled JRE must set it");
            return null;
        }

        String mainClass = resolveMainClass(pid);

        if (mainClass == null) {
            errorLog("The main class to restart with -XstartOnFirstThread could not be determined");
            return null;
        }

        ObjectArrayList<String> jvmArguments = new ObjectArrayList<>();

        jvmArguments.add(javaFile.getPath());
        jvmArguments.add(EngineSetting.STARTUP_FIRST_THREAD_ARGUMENT);
        jvmArguments.add(EngineSetting.STARTUP_RESTARTED_ARGUMENT);
        jvmArguments.addAll(ManagementFactory.getRuntimeMXBean().getInputArguments());
        jvmArguments.add(EngineSetting.STARTUP_CLASS_PATH_ARGUMENT);
        jvmArguments.add(System.getProperty(EngineSetting.STARTUP_CLASS_PATH_PROPERTY));
        jvmArguments.add(mainClass);

        return jvmArguments;
    }

    private static String resolveMainClass(long pid) {

        String mainClass = System.getenv(EngineSetting.STARTUP_MAIN_CLASS_ENV_PREFIX + pid);

        if (mainClass != null)
            return mainClass;

        StackTraceElement[] trace = Thread.currentThread().getStackTrace();

        return trace.length > 0 ? trace[trace.length - 1].getClassName() : null;
    }

    private static void restart(ObjectArrayList<String> jvmArguments) {
        try {

            Process process = new ProcessBuilder(jvmArguments).redirectErrorStream(true).start();
            BufferedReader processOutput = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line;

            while ((line = processOutput.readLine()) != null)
                log(line);

            process.waitFor();
        } catch (Exception e) {
            errorLog("The JVM could not be restarted with -XstartOnFirstThread: " + e.getMessage());
        }
    }
}
