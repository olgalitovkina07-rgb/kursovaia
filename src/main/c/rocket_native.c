#include <jni.h>
#include "rocket_physics_RocketNative.h"

JNIEXPORT jdouble JNICALL Java_rocket_physics_RocketNative_nativeAcceleration
  (JNIEnv *env, jclass cls, jdouble thrust, jdouble mass, jdouble gravity) {
    if (mass == 0.0) {
        return 0.0;
    }
    return (thrust - mass * gravity) / mass;
}
