use std::fmt::Write;

/// Fast line diff with common prefix/suffix trimming and Myers/LCS middle diff.
pub fn line_diff(text_a: &str, text_b: &str) -> String {
    let a: Vec<&str> = text_a.lines().collect();
    let b: Vec<&str> = text_b.lines().collect();

    let mut prefix = 0usize;
    while prefix < a.len() && prefix < b.len() && a[prefix] == b[prefix] {
        prefix += 1;
    }

    let mut suffix = 0usize;
    while suffix + prefix < a.len()
        && suffix + prefix < b.len()
        && a[a.len() - 1 - suffix] == b[b.len() - 1 - suffix]
    {
        suffix += 1;
    }

    let mid_a = &a[prefix..a.len() - suffix];
    let mid_b = &b[prefix..b.len() - suffix];

    let mut ops: Vec<(char, &str)> = Vec::with_capacity(a.len() + b.len());
    for &line in &a[..prefix] {
        ops.push((' ', line));
    }

    diff_middle(mid_a, mid_b, &mut ops);

    for &line in &a[a.len() - suffix..] {
        ops.push((' ', line));
    }

    let added = ops.iter().filter(|(c, _)| *c == '+').count();
    let removed = ops.iter().filter(|(c, _)| *c == '-').count();
    let unchanged = ops.iter().filter(|(c, _)| *c == ' ').count();

    let mut out = String::new();
    let _ = writeln!(
        out,
        "--- a ({} lines)\n+++ b ({} lines)\n@@ +{} -{} ~{} @@",
        a.len(),
        b.len(),
        added,
        removed,
        unchanged
    );
    for (op, line) in ops {
        let _ = writeln!(out, "{op} {line}");
    }
    if out.ends_with('\n') {
        out.pop();
    }
    out
}

fn diff_middle<'a>(a: &[&'a str], b: &[&'a str], ops: &mut Vec<(char, &'a str)>) {
    let n = a.len();
    let m = b.len();
    if n == 0 {
        for &line in b {
            ops.push(('+', line));
        }
        return;
    }
    if m == 0 {
        for &line in a {
            ops.push(('-', line));
        }
        return;
    }

    // Guard memory for huge inputs: fallback to linear delete/insert if DP table would exceed ~4M cells.
    if n.saturating_mul(m) > 4_000_000 {
        for &line in a {
            ops.push(('-', line));
        }
        for &line in b {
            ops.push(('+', line));
        }
        return;
    }

    let cols = m + 1;
    let mut dp = vec![0u32; (n + 1) * cols];
    for i in (0..n).rev() {
        for j in (0..m).rev() {
            dp[i * cols + j] = if a[i] == b[j] {
                dp[(i + 1) * cols + (j + 1)] + 1
            } else {
                dp[(i + 1) * cols + j].max(dp[i * cols + (j + 1)])
            };
        }
    }

    let mut i = 0usize;
    let mut j = 0usize;
    while i < n && j < m {
        if a[i] == b[j] {
            ops.push((' ', a[i]));
            i += 1;
            j += 1;
        } else if dp[(i + 1) * cols + j] >= dp[i * cols + (j + 1)] {
            ops.push(('-', a[i]));
            i += 1;
        } else {
            ops.push(('+', b[j]));
            j += 1;
        }
    }
    while i < n {
        ops.push(('-', a[i]));
        i += 1;
    }
    while j < m {
        ops.push(('+', b[j]));
        j += 1;
    }
}

fn parse_csv_rows(text: &str, delimiter: char) -> Vec<Vec<String>> {
    let mut rows: Vec<Vec<String>> = Vec::new();
    let mut row: Vec<String> = Vec::new();
    let mut field = String::new();
    let mut in_quotes = false;
    let mut chars = text.chars().peekable();

    while let Some(c) = chars.next() {
        if in_quotes {
            if c == '"' {
                if chars.peek() == Some(&'"') {
                    chars.next();
                    field.push('"');
                } else {
                    in_quotes = false;
                }
            } else {
                field.push(c);
            }
        } else if c == '"' && field.is_empty() {
            in_quotes = true;
        } else if c == delimiter {
            row.push(std::mem::take(&mut field));
        } else if c == '\r' {
            if chars.peek() == Some(&'\n') {
                chars.next();
            }
            row.push(std::mem::take(&mut field));
            rows.push(std::mem::take(&mut row));
        } else if c == '\n' {
            row.push(std::mem::take(&mut field));
            rows.push(std::mem::take(&mut row));
        } else {
            field.push(c);
        }
    }

    if !field.is_empty() || !row.is_empty() {
        row.push(field);
        rows.push(row);
    }

    rows
}

/// Computes per-column count, nulls, min, max, mean, and sample stddev for CSV/TSV input.
pub fn column_stats(csv_text: &str, delimiter: char) -> String {
    let rows = parse_csv_rows(csv_text, delimiter);
    if rows.is_empty() {
        return "Empty dataset (0 rows)".to_string();
    }

    let headers = &rows[0];
    let num_cols = rows.iter().map(|r| r.len()).max().unwrap_or(0);
    if num_cols == 0 {
        return "Empty dataset (0 columns)".to_string();
    }

    let data_rows = &rows[1..];
    let mut out = String::new();
    let _ = writeln!(
        out,
        "Rows: {} | Columns: {}",
        data_rows.len(),
        num_cols
    );

    for col in 0..num_cols {
        let name = headers
            .get(col)
            .map(|s| s.trim())
            .filter(|s| !s.is_empty())
            .map(|s| s.to_string())
            .unwrap_or_else(|| format!("col_{col}"));

        let mut count = 0usize;
        let mut nulls = 0usize;
        let mut nums: Vec<f64> = Vec::new();

        for r in data_rows {
            let val = r.get(col).map(|s| s.trim()).unwrap_or("");
            if val.is_empty() {
                nulls += 1;
            } else {
                count += 1;
                if let Ok(v) = val.parse::<f64>() {
                    if v.is_finite() {
                        nums.push(v);
                    }
                }
            }
        }

        if nums.is_empty() {
            let _ = writeln!(
                out,
                "[{name}] count={count}, nulls={nulls}, type=text"
            );
        } else {
            let n = nums.len() as f64;
            let min = nums.iter().copied().fold(f64::INFINITY, f64::min);
            let max = nums.iter().copied().fold(f64::NEG_INFINITY, f64::max);
            let sum: f64 = nums.iter().sum();
            let mean = sum / n;
            let variance = if nums.len() > 1 {
                nums.iter().map(|x| (x - mean) * (x - mean)).sum::<f64>() / (n - 1.0)
            } else {
                0.0
            };
            let stddev = variance.sqrt();
            let _ = writeln!(
                out,
                "[{name}] count={count}, nulls={nulls}, num={}, min={min:.4}, max={max:.4}, mean={mean:.4}, stddev={stddev:.4}",
                nums.len()
            );
        }
    }

    if out.ends_with('\n') {
        out.pop();
    }
    out
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn line_diff_basic() {
        let a = "alpha\nbeta\ngamma\ndelta";
        let b = "alpha\nbeta_2\ngamma\nepsilon";
        let diff = line_diff(a, b);
        assert!(diff.contains("@@ +2 -2 ~2 @@"));
        assert!(diff.contains("  alpha"));
        assert!(diff.contains("- beta"));
        assert!(diff.contains("+ beta_2"));
        assert!(diff.contains("  gamma"));
        assert!(diff.contains("- delta"));
        assert!(diff.contains("+ epsilon"));
    }

    #[test]
    fn line_diff_identical() {
        let a = "one\ntwo";
        let diff = line_diff(a, a);
        assert!(diff.contains("@@ +0 -0 ~2 @@"));
    }

    #[test]
    fn column_stats_quoted_csv() {
        let csv = "name,score,note\n\"Alice, A.\",10,\"ok\"\nBob,20,\nCharlie,30,\"\"\"quoted\"\"\"\nDiana,,missing";
        let stats = column_stats(csv, ',');
        assert!(stats.contains("Rows: 4 | Columns: 3"));
        assert!(stats.contains("[name] count=4, nulls=0, type=text"));
        assert!(stats.contains("[score] count=3, nulls=1, num=3, min=10.0000, max=30.0000, mean=20.0000, stddev=10.0000"));
        assert!(stats.contains("[note] count=3, nulls=1, type=text"));
    }

    #[test]
    fn column_stats_tsv() {
        let tsv = "id\tval\n1\t2.5\n2\t7.5";
        let stats = column_stats(tsv, '\t');
        assert!(stats.contains("[val] count=2, nulls=0, num=2, min=2.5000, max=7.5000, mean=5.0000"));
    }
}
