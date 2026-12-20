// Host JNI/JS type stand-ins around the UNCHANGED upstream UnboxValue function.
// This is a transport contract regression, not execution of libxul or Android.
#include <cassert>
#include <iostream>
using nsresult=int;
constexpr int NS_OK=0,NS_ERROR_INVALID_ARG=1;
#define NS_WARNING(message) ((void)0)
using jboolean=bool;using jint=int;using jdouble=double;
using jbooleanArray=void*;using jintArray=void*;using jdoubleArray=void*;
struct JNIEnv {void GetBooleanArrayElements();void ReleaseBooleanArrayElements();void GetIntArrayElements();void ReleaseIntArrayElements();void GetDoubleArrayElements();void ReleaseDoubleArrayElements();};
struct JSContext {};
namespace JS {
 struct Value {};
 template<class T>struct MutableHandle{void setNull(){}void setBoolean(bool){}void setInt32(int){}void set(T){};};
 Value BooleanValue(bool){return{};}Value Int32Value(int){return{};}
}
JS::Value JS_NumberValue(double){return{};}
namespace jni {
 template<int N>struct Type{static constexpr int kind=N;};
 using Boolean=Type<1>;using Integer=Type<2>;using Byte=Type<3>;using Short=Type<4>;using Double=Type<5>;using Float=Type<6>;using Long=Type<7>;using String=Type<8>;using Character=Type<9>;using BooleanArray=Type<10>;using IntArray=Type<11>;using DoubleArray=Type<12>;
 struct Object {struct LocalRef {int kind;explicit operator bool()const{return kind!=0;}template<class T>bool IsInstanceOf()const{return kind==T::kind;}void* Env()const{return nullptr;}};};
 template<class Native>Native Java2Native(const Object::LocalRef&,void*){return{};}
}
namespace java {
 using GeckoBundle=jni::Type<13>;
 namespace sdk {
  struct Number{struct Ref{static Ref* From(const jni::Object::LocalRef&){static Ref r;return&r;}int IntValue(){return 0;}double DoubleValue(){return 0;}};};
  struct String{static jni::Object::LocalRef ValueOf(const jni::Object::LocalRef&){return{8};}};
 }
}
using StringArray=jni::Type<14>;using GeckoBundleArray=jni::Type<15>;
int bundles=0,strings=0;
nsresult UnboxString(JSContext*,const jni::Object::LocalRef&,JS::MutableHandle<JS::Value>){strings++;return NS_OK;}
nsresult UnboxBundle(JSContext*,const jni::Object::LocalRef&,JS::MutableHandle<JS::Value>){bundles++;return NS_OK;}
template<class T,class J,class A,auto Get,auto Release,auto Convert>nsresult UnboxArrayPrimitive(JSContext*,const jni::Object::LocalRef&,JS::MutableHandle<JS::Value>){return NS_OK;}
template<auto Unbox>nsresult UnboxArrayObject(JSContext*,const jni::Object::LocalRef&,JS::MutableHandle<JS::Value>){return NS_OK;}
// Test runner inserts the exact hash-pinned upstream function here.
/* UPSTREAM_FUNCTION */
int main(){JSContext context;JS::MutableHandle<JS::Value> out;
 assert(UnboxValue(&context,{99},out)==NS_ERROR_INVALID_ARG); // org.json.JSONObject: not an accepted JNI class.
 assert(bundles==0&&strings==0);
 assert(UnboxValue(&context,{13},out)==NS_OK&&bundles==1);
 assert(UnboxValue(&context,{8},out)==NS_OK&&strings==1);
 assert(UnboxValue(&context,{1},out)==NS_OK);
 assert(UnboxValue(&context,{7},out)==NS_OK);
 assert(UnboxValue(&context,{14},out)==NS_OK);
 std::cout<<"PASS original upstream UnboxValue rejects an unsupported JSONObject class and accepts GeckoBundle, strings, booleans, numbers and origin arrays (host type stand-ins).\n";
}
