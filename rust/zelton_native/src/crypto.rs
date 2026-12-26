use sha1::Digest as _;
use sha2::{Sha256, Sha512};

fn to_hex(bytes: &[u8]) -> String {
    const HEX: &[u8; 16] = b"0123456789abcdef";
    let mut out = String::with_capacity(bytes.len() * 2);
    for &b in bytes {
        out.push(HEX[(b >> 4) as usize] as char);
        out.push(HEX[(b & 0x0f) as usize] as char);
    }
    out
}

pub fn sha256_hex(data: &[u8]) -> String {
    let mut hasher = Sha256::new();
    hasher.update(data);
    to_hex(&hasher.finalize())
}

pub fn sha512_hex(data: &[u8]) -> String {
    let mut hasher = Sha512::new();
    hasher.update(data);
    to_hex(&hasher.finalize())
}

pub fn sha1_hex(data: &[u8]) -> String {
    let mut hasher = sha1::Sha1::new();
    hasher.update(data);
    to_hex(&hasher.finalize())
}

pub fn md5_hex(data: &[u8]) -> String {
    let mut hasher = md5::Md5::new();
    hasher.update(data);
    to_hex(&hasher.finalize())
}

pub fn compute_digests(data: &[u8], algo: &str) -> String {
    match algo.trim().to_ascii_uppercase().as_str() {
        "SHA-256" | "SHA256" => sha256_hex(data),
        "SHA-512" | "SHA512" => sha512_hex(data),
        "SHA-1" | "SHA1" => sha1_hex(data),
        "MD5" => md5_hex(data),
        "ALL" => format!(
            "SHA-256: {}\nSHA-512: {}\nSHA-1:   {}\nMD5:     {}",
            sha256_hex(data),
            sha512_hex(data),
            sha1_hex(data),
            md5_hex(data)
        ),
        other => format!("Unsupported algorithm: {other}"),
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn known_vectors_empty() {
        assert_eq!(
            compute_digests(b"", "SHA-256"),
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"
        );
        assert_eq!(
            compute_digests(b"", "SHA-1"),
            "da39a3ee5e6b4b0d3255bfef95601890afd80709"
        );
        assert_eq!(
            compute_digests(b"", "MD5"),
            "d41d8cd98f00b204e9800998ecf8427e"
        );
        assert_eq!(
            compute_digests(b"", "SHA-512"),
            "cf83e1357eefb8bdf1542850d66d8007d620e4050b5715dc83f4a921d36ce9ce47d0d13c5d85f2b0ff8318d2877eec2f63b931bd47417a81a538327af927da3e"
        );
    }

    #[test]
    fn known_vectors_abc() {
        assert_eq!(
            compute_digests(b"abc", "SHA-256"),
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
        );
        assert_eq!(
            compute_digests(b"abc", "MD5"),
            "900150983cd24fb0d6963f7d28e17f72"
        );
    }

    #[test]
    fn all_format_contains_all_algos() {
        let out = compute_digests(b"zelton", "All");
        assert!(out.contains("SHA-256:"));
        assert!(out.contains("SHA-512:"));
        assert!(out.contains("SHA-1:"));
        assert!(out.contains("MD5:"));
    }
}
