#[inline]
fn unpack_argb(px: i32) -> (u8, u8, u8, u8) {
    let u = px as u32;
    (
        ((u >> 24) & 0xff) as u8,
        ((u >> 16) & 0xff) as u8,
        ((u >> 8) & 0xff) as u8,
        (u & 0xff) as u8,
    )
}

#[inline]
fn pack_argb(a: u8, r: u8, g: u8, b: u8) -> i32 {
    (((a as u32) << 24) | ((r as u32) << 16) | ((g as u32) << 8) | (b as u32)) as i32
}

#[inline]
fn clamp_u8(v: i32) -> u8 {
    v.clamp(0, 255) as u8
}

#[derive(Clone, Copy)]
struct ColorBucket {
    r: u8,
    g: u8,
    b: u8,
    count: u32,
}

fn build_median_cut_palette(argb: &[i32], target_colors: usize) -> Vec<[u8; 3]> {
    let target = target_colors.clamp(2, 256);
    // 5-bit per channel RGB555 histogram (32768 buckets).
    let mut counts = vec![0u32; 32768];
    let mut sum_r = vec![0u64; 32768];
    let mut sum_g = vec![0u64; 32768];
    let mut sum_b = vec![0u64; 32768];

    for &px in argb {
        let (_, r, g, b) = unpack_argb(px);
        let idx = (((r as usize) >> 3) << 10) | (((g as usize) >> 3) << 5) | ((b as usize) >> 3);
        counts[idx] += 1;
        sum_r[idx] += r as u64;
        sum_g[idx] += g as u64;
        sum_b[idx] += b as u64;
    }

    let mut buckets: Vec<ColorBucket> = Vec::new();
    for i in 0..32768 {
        let c = counts[i];
        if c > 0 {
            buckets.push(ColorBucket {
                r: (sum_r[i] / c as u64) as u8,
                g: (sum_g[i] / c as u64) as u8,
                b: (sum_b[i] / c as u64) as u8,
                count: c,
            });
        }
    }

    if buckets.is_empty() {
        return vec![[0, 0, 0]];
    }

    let mut boxes: Vec<Vec<ColorBucket>> = vec![buckets];
    while boxes.len() < target {
        let mut best_idx = None;
        let mut best_score = 0u64;

        for (i, bx) in boxes.iter().enumerate() {
            if bx.len() <= 1 {
                continue;
            }
            let (mut min_r, mut max_r) = (255u8, 0u8);
            let (mut min_g, mut max_g) = (255u8, 0u8);
            let (mut min_b, mut max_b) = (255u8, 0u8);
            let mut total = 0u64;
            for b in bx {
                min_r = min_r.min(b.r);
                max_r = max_r.max(b.r);
                min_g = min_g.min(b.g);
                max_g = max_g.max(b.g);
                min_b = min_b.min(b.b);
                max_b = max_b.max(b.b);
                total += b.count as u64;
            }
            let range = (max_r - min_r).max(max_g - min_g).max(max_b - min_b) as u64;
            let score = range * total;
            if score > best_score {
                best_score = score;
                best_idx = Some(i);
            }
        }

        let Some(idx) = best_idx else {
            break;
        };

        let mut bx = boxes.swap_remove(idx);
        let (mut min_r, mut max_r) = (255u8, 0u8);
        let (mut min_g, mut max_g) = (255u8, 0u8);
        let (mut min_b, mut max_b) = (255u8, 0u8);
        for b in &bx {
            min_r = min_r.min(b.r);
            max_r = max_r.max(b.r);
            min_g = min_g.min(b.g);
            max_g = max_g.max(b.g);
            min_b = min_b.min(b.b);
            max_b = max_b.max(b.b);
        }
        let rr = max_r - min_r;
        let rg = max_g - min_g;
        let rb = max_b - min_b;

        if rr >= rg && rr >= rb {
            bx.sort_unstable_by_key(|c| c.r);
        } else if rg >= rb {
            bx.sort_unstable_by_key(|c| c.g);
        } else {
            bx.sort_unstable_by_key(|c| c.b);
        }

        let total: u64 = bx.iter().map(|c| c.count as u64).sum();
        let half = total / 2;
        let mut acc = 0u64;
        let mut split = 1usize;
        for (i, c) in bx.iter().enumerate() {
            acc += c.count as u64;
            if acc >= half && i + 1 < bx.len() {
                split = i + 1;
                break;
            }
        }
        if split == 0 {
            split = 1;
        }
        let right = bx.split_off(split);
        boxes.push(bx);
        boxes.push(right);
    }

    boxes
        .into_iter()
        .map(|bx| {
            let (mut sr, mut sg, mut sb, mut tot) = (0u64, 0u64, 0u64, 0u64);
            for c in bx {
                let w = c.count as u64;
                sr += c.r as u64 * w;
                sg += c.g as u64 * w;
                sb += c.b as u64 * w;
                tot += w;
            }
            if tot == 0 {
                [0, 0, 0]
            } else {
                [(sr / tot) as u8, (sg / tot) as u8, (sb / tot) as u8]
            }
        })
        .collect()
}

#[inline]
fn nearest_palette_index(palette: &[[u8; 3]], r: i32, g: i32, b: i32) -> usize {
    let mut best_idx = 0usize;
    let mut best_dist = i32::MAX;
    for (i, &[pr, pg, pb]) in palette.iter().enumerate() {
        let dr = r - pr as i32;
        let dg = g - pg as i32;
        let db = b - pb as i32;
        let dist = dr * dr + dg * dg + db * db;
        if dist < best_dist {
            best_dist = dist;
            best_idx = i;
            if dist == 0 {
                break;
            }
        }
    }
    best_idx
}

/// Quantizes ARGB pixels to up to 256 colors with optional Floyd-Steinberg dithering.
/// Output format: `[768-byte RGB palette (256 * 3) || width * height indexed pixels]`.
pub fn quantize_and_dither_frame(
    argb: &[i32],
    width: usize,
    height: usize,
    palette_size: usize,
    dither: bool,
) -> Vec<u8> {
    let pixel_count = width.saturating_mul(height);
    let mut out = vec![0u8; 768 + pixel_count];
    if pixel_count == 0 || argb.len() < pixel_count {
        return out;
    }

    let palette = build_median_cut_palette(&argb[..pixel_count], palette_size);
    for (i, &[r, g, b]) in palette.iter().take(256).enumerate() {
        out[i * 3] = r;
        out[i * 3 + 1] = g;
        out[i * 3 + 2] = b;
    }

    if !dither {
        for (i, &px) in argb[..pixel_count].iter().enumerate() {
            let (_, r, g, b) = unpack_argb(px);
            out[768 + i] = nearest_palette_index(&palette, r as i32, g as i32, b as i32) as u8;
        }
        return out;
    }

    // Floyd-Steinberg error diffusion using 16x fixed-point error buffers.
    let stride = width + 2;
    let mut err_curr = vec![[0i32; 3]; stride];
    let mut err_next = vec![[0i32; 3]; stride];

    for y in 0..height {
        err_next.fill([0, 0, 0]);
        for x in 0..width {
            let px = argb[y * width + x];
            let (_, r0, g0, b0) = unpack_argb(px);
            let e = err_curr[x + 1];
            let r = (r0 as i32 + (e[0] + 8) / 16).clamp(0, 255);
            let g = (g0 as i32 + (e[1] + 8) / 16).clamp(0, 255);
            let b = (b0 as i32 + (e[2] + 8) / 16).clamp(0, 255);

            let idx = nearest_palette_index(&palette, r, g, b);
            out[768 + y * width + x] = idx as u8;

            let [pr, pg, pb] = palette[idx];
            let dr = r - pr as i32;
            let dg = g - pg as i32;
            let db = b - pb as i32;

            err_curr[x + 2][0] += dr * 7;
            err_curr[x + 2][1] += dg * 7;
            err_curr[x + 2][2] += db * 7;

            err_next[x][0] += dr * 3;
            err_next[x][1] += dg * 3;
            err_next[x][2] += db * 3;

            err_next[x + 1][0] += dr * 5;
            err_next[x + 1][1] += dg * 5;
            err_next[x + 1][2] += db * 5;

            err_next[x + 2][0] += dr;
            err_next[x + 2][1] += dg;
            err_next[x + 2][2] += db;
        }
        std::mem::swap(&mut err_curr, &mut err_next);
    }

    out
}

/// Applies pixel filters:
/// 0 = grayscale, 1 = sepia, 2 = pixelate, 3 = separable box blur, 4 = sharpen, 5 = chroma/solid bg removal.
pub fn apply_pixel_filter(
    argb: &[i32],
    width: usize,
    height: usize,
    mode: i32,
    param: f32,
) -> Vec<i32> {
    let n = width.saturating_mul(height);
    if n == 0 || argb.len() < n {
        return Vec::new();
    }
    let src = &argb[..n];

    match mode {
        0 => src
            .iter()
            .map(|&px| {
                let (a, r, g, b) = unpack_argb(px);
                let luma = ((77 * r as u32 + 150 * g as u32 + 29 * b as u32) >> 8) as u8;
                pack_argb(a, luma, luma, luma)
            })
            .collect(),
        1 => src
            .iter()
            .map(|&px| {
                let (a, r, g, b) = unpack_argb(px);
                let rf = r as f32;
                let gf = g as f32;
                let bf = b as f32;
                let sr = (0.393 * rf + 0.769 * gf + 0.189 * bf).round() as i32;
                let sg = (0.349 * rf + 0.686 * gf + 0.168 * bf).round() as i32;
                let sb = (0.272 * rf + 0.534 * gf + 0.131 * bf).round() as i32;
                pack_argb(a, clamp_u8(sr), clamp_u8(sg), clamp_u8(sb))
            })
            .collect(),
        2 => {
            let block = param.round().max(2.0) as usize;
            let mut out = vec![0i32; n];
            let mut by = 0;
            while by < height {
                let y_end = (by + block).min(height);
                let mut bx = 0;
                while bx < width {
                    let x_end = (bx + block).min(width);
                    let (mut sa, mut sr, mut sg, mut sb, mut cnt) = (0u64, 0u64, 0u64, 0u64, 0u64);
                    for y in by..y_end {
                        for x in bx..x_end {
                            let (a, r, g, b) = unpack_argb(src[y * width + x]);
                            sa += a as u64;
                            sr += r as u64;
                            sg += g as u64;
                            sb += b as u64;
                            cnt += 1;
                        }
                    }
                    let avg = pack_argb(
                        (sa / cnt) as u8,
                        (sr / cnt) as u8,
                        (sg / cnt) as u8,
                        (sb / cnt) as u8,
                    );
                    for y in by..y_end {
                        for x in bx..x_end {
                            out[y * width + x] = avg;
                        }
                    }
                    bx += block;
                }
                by += block;
            }
            out
        }
        3 => {
            let radius = param.round().clamp(1.0, 24.0) as isize;
            let mut horiz = vec![0i32; n];
            // Horizontal pass
            for y in 0..height {
                let row = &src[y * width..(y + 1) * width];
                let mut sa = 0i32;
                let mut sr = 0i32;
                let mut sg = 0i32;
                let mut sb = 0i32;
                let mut cnt = 0i32;
                for x in 0..=(radius.min(width as isize - 1)) {
                    let (a, r, g, b) = unpack_argb(row[x as usize]);
                    sa += a as i32;
                    sr += r as i32;
                    sg += g as i32;
                    sb += b as i32;
                    cnt += 1;
                }
                for x in 0..width {
                    horiz[y * width + x] = pack_argb(
                        (sa / cnt) as u8,
                        (sr / cnt) as u8,
                        (sg / cnt) as u8,
                        (sb / cnt) as u8,
                    );
                    let add_x = x as isize + radius + 1;
                    if add_x < width as isize {
                        let (a, r, g, b) = unpack_argb(row[add_x as usize]);
                        sa += a as i32;
                        sr += r as i32;
                        sg += g as i32;
                        sb += b as i32;
                        cnt += 1;
                    }
                    let rem_x = x as isize - radius;
                    if rem_x >= 0 {
                        let (a, r, g, b) = unpack_argb(row[rem_x as usize]);
                        sa -= a as i32;
                        sr -= r as i32;
                        sg -= g as i32;
                        sb -= b as i32;
                        cnt -= 1;
                    }
                }
            }
            // Vertical pass
            let mut out = vec![0i32; n];
            for x in 0..width {
                let mut sa = 0i32;
                let mut sr = 0i32;
                let mut sg = 0i32;
                let mut sb = 0i32;
                let mut cnt = 0i32;
                for y in 0..=(radius.min(height as isize - 1)) {
                    let (a, r, g, b) = unpack_argb(horiz[y as usize * width + x]);
                    sa += a as i32;
                    sr += r as i32;
                    sg += g as i32;
                    sb += b as i32;
                    cnt += 1;
                }
                for y in 0..height {
                    out[y * width + x] = pack_argb(
                        (sa / cnt) as u8,
                        (sr / cnt) as u8,
                        (sg / cnt) as u8,
                        (sb / cnt) as u8,
                    );
                    let add_y = y as isize + radius + 1;
                    if add_y < height as isize {
                        let (a, r, g, b) = unpack_argb(horiz[add_y as usize * width + x]);
                        sa += a as i32;
                        sr += r as i32;
                        sg += g as i32;
                        sb += b as i32;
                        cnt += 1;
                    }
                    let rem_y = y as isize - radius;
                    if rem_y >= 0 {
                        let (a, r, g, b) = unpack_argb(horiz[rem_y as usize * width + x]);
                        sa -= a as i32;
                        sr -= r as i32;
                        sg -= g as i32;
                        sb -= b as i32;
                        cnt -= 1;
                    }
                }
            }
            out
        }
        4 => {
            let s = param.clamp(0.0, 5.0);
            let mut out = vec![0i32; n];
            for y in 0..height {
                for x in 0..width {
                    let (a, cr, cg, cb) = unpack_argb(src[y * width + x]);
                    let top = src[y.saturating_sub(1) * width + x];
                    let bot = src[(y + 1).min(height - 1) * width + x];
                    let left = src[y * width + x.saturating_sub(1)];
                    let right = src[y * width + (x + 1).min(width - 1)];

                    let (_, tr, tg, tb) = unpack_argb(top);
                    let (_, br, bg, bb) = unpack_argb(bot);
                    let (_, lr, lg, lb) = unpack_argb(left);
                    let (_, rr, rg, rb) = unpack_argb(right);

                    let nr = cr as f32 * (1.0 + 4.0 * s)
                        - s * (tr as f32 + br as f32 + lr as f32 + rr as f32);
                    let ng = cg as f32 * (1.0 + 4.0 * s)
                        - s * (tg as f32 + bg as f32 + lg as f32 + rg as f32);
                    let nb = cb as f32 * (1.0 + 4.0 * s)
                        - s * (tb as f32 + bb as f32 + lb as f32 + rb as f32);

                    out[y * width + x] = pack_argb(
                        a,
                        clamp_u8(nr.round() as i32),
                        clamp_u8(ng.round() as i32),
                        clamp_u8(nb.round() as i32),
                    );
                }
            }
            out
        }
        5 => {
            // Sample 4 corners and take their average as background reference.
            let corners = [
                src[0],
                src[width - 1],
                src[(height - 1) * width],
                src[n - 1],
            ];
            let (mut br, mut bg, mut bb) = (0i32, 0i32, 0i32);
            for &c in &corners {
                let (_, r, g, b) = unpack_argb(c);
                br += r as i32;
                bg += g as i32;
                bb += b as i32;
            }
            br /= 4;
            bg /= 4;
            bb /= 4;

            let thresh_sq = (param.max(0.0) * param.max(0.0)) as i32;
            src.iter()
                .map(|&px| {
                    let (a, r, g, b) = unpack_argb(px);
                    let dr = r as i32 - br;
                    let dg = g as i32 - bg;
                    let db = b as i32 - bb;
                    if dr * dr + dg * dg + db * db <= thresh_sq {
                        pack_argb(0, r, g, b)
                    } else {
                        pack_argb(a, r, g, b)
                    }
                })
                .collect()
        }
        _ => src.to_vec(),
    }
}

/// Extracts up to `max_colors` dominant ARGB colors sorted by dominance with minimum perceptual spacing.
pub fn extract_dominant_colors(argb: &[i32], max_colors: usize) -> Vec<i32> {
    if argb.is_empty() || max_colors == 0 {
        return Vec::new();
    }

    // 4-bit per channel RGB444 histogram (4096 buckets).
    let mut counts = vec![0u32; 4096];
    let mut sum_r = vec![0u64; 4096];
    let mut sum_g = vec![0u64; 4096];
    let mut sum_b = vec![0u64; 4096];

    for &px in argb {
        let (a, r, g, b) = unpack_argb(px);
        if a < 128 {
            continue;
        }
        let idx = (((r as usize) >> 4) << 8) | (((g as usize) >> 4) << 4) | ((b as usize) >> 4);
        counts[idx] += 1;
        sum_r[idx] += r as u64;
        sum_g[idx] += g as u64;
        sum_b[idx] += b as u64;
    }

    let mut entries: Vec<(u32, [u8; 3])> = counts
        .iter()
        .enumerate()
        .filter(|(_, &c)| c > 0)
        .map(|(i, &c)| {
            (
                c,
                [
                    (sum_r[i] / c as u64) as u8,
                    (sum_g[i] / c as u64) as u8,
                    (sum_b[i] / c as u64) as u8,
                ],
            )
        })
        .collect();

    entries.sort_unstable_by(|a, b| b.0.cmp(&a.0));

    let mut chosen: Vec<[u8; 3]> = Vec::with_capacity(max_colors);
    let min_dist_sq = 36 * 36;
    for (_, rgb) in &entries {
        if chosen.len() >= max_colors {
            break;
        }
        let far_enough = chosen.iter().all(|c| {
            let dr = rgb[0] as i32 - c[0] as i32;
            let dg = rgb[1] as i32 - c[1] as i32;
            let db = rgb[2] as i32 - c[2] as i32;
            dr * dr + dg * dg + db * db >= min_dist_sq
        });
        if far_enough {
            chosen.push(*rgb);
        }
    }

    if chosen.len() < max_colors {
        for (_, rgb) in &entries {
            if chosen.len() >= max_colors {
                break;
            }
            if !chosen.contains(rgb) {
                chosen.push(*rgb);
            }
        }
    }

    chosen
        .into_iter()
        .map(|[r, g, b]| pack_argb(255, r, g, b))
        .collect()
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn quantize_and_dither_layout_and_accuracy() {
        let mut pixels = Vec::with_capacity(64);
        for i in 0..64 {
            let r = ((i * 4) & 0xff) as u8;
            let g = ((255 - i * 4) & 0xff) as u8;
            let b = ((i * 7) & 0xff) as u8;
            pixels.push(pack_argb(255, r, g, b));
        }

        let no_dither = quantize_and_dither_frame(&pixels, 8, 8, 16, false);
        assert_eq!(no_dither.len(), 768 + 64);

        let with_dither = quantize_and_dither_frame(&pixels, 8, 8, 16, true);
        assert_eq!(with_dither.len(), 768 + 64);
        assert!(with_dither[768..].iter().all(|&idx| (idx as usize) < 16));
    }

    #[test]
    fn filters_grayscale_sepia_pixelate_blur_sharpen_chroma() {
        let red = pack_argb(255, 200, 40, 20);
        let blue = pack_argb(255, 20, 40, 200);
        let img = vec![red, red, blue, blue, red, red, blue, blue, red, red, blue, blue, red, red, blue, blue];

        let gray = apply_pixel_filter(&img, 4, 4, 0, 0.0);
        let (a, r, g, b) = unpack_argb(gray[0]);
        assert_eq!(a, 255);
        assert_eq!(r, g);
        assert_eq!(g, b);

        let sepia = apply_pixel_filter(&img, 4, 4, 1, 0.0);
        assert_ne!(sepia[0], img[0]);

        let pix = apply_pixel_filter(&img, 4, 4, 2, 2.0);
        assert_eq!(pix[0], pix[1]);
        assert_eq!(pix[0], pix[4]);

        let blur = apply_pixel_filter(&img, 4, 4, 3, 1.0);
        assert_eq!(blur.len(), 16);

        let sharp = apply_pixel_filter(&img, 4, 4, 4, 0.5);
        assert_eq!(sharp.len(), 16);

        let bg = pack_argb(255, 0, 255, 0);
        let fg = pack_argb(255, 255, 0, 0);
        let chroma_img = vec![bg, bg, bg, bg, fg, fg, bg, bg, bg];
        let keyed = apply_pixel_filter(&chroma_img, 3, 3, 5, 30.0);
        assert_eq!(unpack_argb(keyed[0]).0, 0);
        assert_eq!(unpack_argb(keyed[4]).0, 255);
    }

    #[test]
    fn dominant_colors_sorted_by_frequency() {
        let mut img = vec![pack_argb(255, 10, 20, 240); 50];
        img.extend(vec![pack_argb(255, 240, 20, 10); 30]);
        img.extend(vec![pack_argb(255, 20, 220, 30); 10]);

        let top = extract_dominant_colors(&img, 3);
        assert_eq!(top.len(), 3);
        assert_eq!(top[0], pack_argb(255, 10, 20, 240));
        assert_eq!(top[1], pack_argb(255, 240, 20, 10));
        assert_eq!(top[2], pack_argb(255, 20, 220, 30));
    }
}
