pub mod crypto;
pub mod diff_data;
pub mod media;

use jni::objects::{JByteArray, JIntArray, JObject, JString};
use jni::sys::{jboolean, jchar, jint, jfloat, jstring, JNI_TRUE};
use jni::JNIEnv;

fn empty_jstring(env: &mut JNIEnv, s: &str) -> jstring {
    env.new_string(s)
        .map(|js| js.into_raw())
        .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_com_zelton_core_rust_ZeltonNativeBridge_nativeVersion(
    mut env: JNIEnv,
    _this: JObject,
) -> jstring {
    empty_jstring(&mut env, "zelton_native 0.1.0 (rust)")
}

#[no_mangle]
pub extern "system" fn Java_com_zelton_core_rust_ZeltonNativeBridge_nativeQuantizeAndDitherFrame<
    'local,
>(
    env: JNIEnv<'local>,
    _this: JObject<'local>,
    argb: JIntArray<'local>,
    width: jint,
    height: jint,
    palette_size: jint,
    dither: jboolean,
) -> JByteArray<'local> {
    let w = width.max(0) as usize;
    let h = height.max(0) as usize;
    let ps = palette_size.max(2) as usize;
    let len = match env.get_array_length(&argb) {
        Ok(l) if l > 0 => l as usize,
        _ => {
            return env
                .byte_array_from_slice(&[])
                .unwrap_or_else(|_| JByteArray::default())
        }
    };
    let mut buf = vec![0i32; len];
    if env.get_int_array_region(&argb, 0, &mut buf).is_err() {
        return env
            .byte_array_from_slice(&[])
            .unwrap_or_else(|_| JByteArray::default());
    }
    let result = media::quantize_and_dither_frame(&buf, w, h, ps, dither == JNI_TRUE);
    env.byte_array_from_slice(&result)
        .unwrap_or_else(|_| JByteArray::default())
}

#[no_mangle]
pub extern "system" fn Java_com_zelton_core_rust_ZeltonNativeBridge_nativeApplyPixelFilter<
    'local,
>(
    env: JNIEnv<'local>,
    _this: JObject<'local>,
    argb: JIntArray<'local>,
    width: jint,
    height: jint,
    mode: jint,
    param: jfloat,
) -> JIntArray<'local> {
    let w = width.max(0) as usize;
    let h = height.max(0) as usize;
    let len = match env.get_array_length(&argb) {
        Ok(l) if l > 0 => l as usize,
        _ => {
            return env
                .new_int_array(0)
                .unwrap_or_else(|_| JIntArray::default())
        }
    };
    let mut buf = vec![0i32; len];
    if env.get_int_array_region(&argb, 0, &mut buf).is_err() {
        return env
            .new_int_array(0)
            .unwrap_or_else(|_| JIntArray::default());
    }
    let result = media::apply_pixel_filter(&buf, w, h, mode, param);
    match env.new_int_array(result.len() as i32) {
        Ok(arr) => {
            let _ = env.set_int_array_region(&arr, 0, &result);
            arr
        }
        Err(_) => JIntArray::default(),
    }
}

#[no_mangle]
pub extern "system" fn Java_com_zelton_core_rust_ZeltonNativeBridge_nativeExtractDominantColors<
    'local,
>(
    env: JNIEnv<'local>,
    _this: JObject<'local>,
    argb: JIntArray<'local>,
    max_colors: jint,
) -> JIntArray<'local> {
    let len = match env.get_array_length(&argb) {
        Ok(l) if l > 0 => l as usize,
        _ => {
            return env
                .new_int_array(0)
                .unwrap_or_else(|_| JIntArray::default())
        }
    };
    let mut buf = vec![0i32; len];
    if env.get_int_array_region(&argb, 0, &mut buf).is_err() {
        return env
            .new_int_array(0)
            .unwrap_or_else(|_| JIntArray::default());
    }
    let result = media::extract_dominant_colors(&buf, max_colors.max(0) as usize);
    match env.new_int_array(result.len() as i32) {
        Ok(arr) => {
            let _ = env.set_int_array_region(&arr, 0, &result);
            arr
        }
        Err(_) => JIntArray::default(),
    }
}

#[no_mangle]
pub extern "system" fn Java_com_zelton_core_rust_ZeltonNativeBridge_nativeComputeDigests<'local>(
    mut env: JNIEnv<'local>,
    _this: JObject<'local>,
    data: JByteArray<'local>,
    algo: JString<'local>,
) -> jstring {
    let bytes = match env.convert_byte_array(&data) {
        Ok(b) => b,
        Err(_) => return empty_jstring(&mut env, ""),
    };
    let algo_str: String = match env.get_string(&algo) {
        Ok(s) => s.into(),
        Err(_) => return empty_jstring(&mut env, ""),
    };
    let out = crypto::compute_digests(&bytes, &algo_str);
    empty_jstring(&mut env, &out)
}

#[no_mangle]
pub extern "system" fn Java_com_zelton_core_rust_ZeltonNativeBridge_nativeLineDiff<'local>(
    mut env: JNIEnv<'local>,
    _this: JObject<'local>,
    text_a: JString<'local>,
    text_b: JString<'local>,
) -> jstring {
    let a: String = match env.get_string(&text_a) {
        Ok(s) => s.into(),
        Err(_) => return empty_jstring(&mut env, ""),
    };
    let b: String = match env.get_string(&text_b) {
        Ok(s) => s.into(),
        Err(_) => return empty_jstring(&mut env, ""),
    };
    let out = diff_data::line_diff(&a, &b);
    empty_jstring(&mut env, &out)
}

#[no_mangle]
pub extern "system" fn Java_com_zelton_core_rust_ZeltonNativeBridge_nativeColumnStats<'local>(
    mut env: JNIEnv<'local>,
    _this: JObject<'local>,
    csv_text: JString<'local>,
    delimiter: jchar,
) -> jstring {
    let text: String = match env.get_string(&csv_text) {
        Ok(s) => s.into(),
        Err(_) => return empty_jstring(&mut env, ""),
    };
    let delim = char::from_u32(delimiter as u32).unwrap_or(',');
    let out = diff_data::column_stats(&text, delim);
    empty_jstring(&mut env, &out)
}
