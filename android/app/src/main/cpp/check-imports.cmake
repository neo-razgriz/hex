# Fails the build if a native library imports a call that starts, replaces or traces a process, or loads a shared
# object, or exports anything but JNI entry points.
# PROOF OF CONCEPT EXEMPTION: sherpa-onnx's prebuilt library (Labs > Hebrew dictation > Fast model) links ONNX Runtime,
# which imports dlopen, and exports more than JNI entry points. Only those two rules are skipped for it. It stays
# barred from fork, exec, prctl and system. Hex may not be listed on Google Play with a dlopen import: before this
# ships, build it without one or drop the Fast model.
set(PREBUILT_ONNX FALSE)
if(LIB MATCHES "libsherpa-onnx-jni\\.so$")
    # The exemption is for this one build of the library (arm64-v8a, sherpa-onnx v1.12.9), not for any file with its name.
    file(SHA256 "${LIB}" lib_sha256)
    if(NOT lib_sha256 STREQUAL "7bcd61d4f4acf2df34e8ea3e42ca49c20e0eb2297af5ed1a6d196d639419f476")
        message(FATAL_ERROR "${LIB} is not the sherpa-onnx library the import check was written for (${lib_sha256})")
    endif()
    set(PREBUILT_ONNX TRUE)
endif()
execute_process(COMMAND "${NM}" -D --undefined-only "${LIB}" OUTPUT_VARIABLE imports COMMAND_ERROR_IS_FATAL ANY)
foreach(name fork execlp execve prctl dlopen system)
    if(PREBUILT_ONNX AND name STREQUAL "dlopen")
        continue()
    endif()
    if(imports MATCHES " U ${name}(@|\n)")
        message(FATAL_ERROR "${LIB} imports ${name}")
    endif()
endforeach()
if(PREBUILT_ONNX)
    return()
endif()
execute_process(COMMAND "${NM}" -D --defined-only "${LIB}" OUTPUT_VARIABLE exports COMMAND_ERROR_IS_FATAL ANY)
string(REGEX REPLACE "\n$" "" exports "${exports}")
string(REPLACE "\n" ";" exports "${exports}")
foreach(line IN LISTS exports)
    if(NOT line MATCHES " (Java_[A-Za-z0-9_]+|JNI_OnLoad|JNI_OnUnload)(@|$)")
        message(FATAL_ERROR "${LIB} exports more than JNI entry points: ${line}")
    endif()
endforeach()
