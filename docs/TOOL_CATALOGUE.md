# Zelton Tool Catalogue

Every tool listed below has a complete native Android/Kotlin implementation registered in `ToolRegistry` (104 total tools across 9 categories).

## Implemented Tools (104)

### Image (`:tools:image` — 21 tools)
- `image_compress` — Image Compressor (JPEG / WebP quality slider & byte delta)
- `image_convert` — Image Converter (JPEG / PNG / WebP)
- `image_resize` — Image Resizer (custom dimensions with optional aspect lock)
- `image_crop` — Image Cropper (1:1, 4:3, 16:9, center inset %)
- `image_rotate` — Image Rotator (90°, 180°, 270°, 45°)
- `image_flip` — Image Flipper (horizontal, vertical, both)
- `image_filters` — Image Filters (brightness, contrast, saturation via `ColorMatrix`)
- `image_grayscale` — Grayscale Converter
- `image_sepia` — Sepia Filter
- `image_watermark` — Watermark Creator (custom text, position, opacity)
- `image_metadata` — Image Metadata Viewer (EXIF viewer + optional metadata strip export)
- `image_color_extract` — Color Extractor (dominant HEX/RGB percentages)
- `image_palette` — Palette Generator (5-color visual swatch PNG)
- `image_pixelate` — Image Pixelator
- `image_blur` — Image Blur (adjustable box blur)
- `image_sharpen` — Image Sharpen (3×3 convolution)
- `image_meme` — Meme Generator (top & bottom outlined captions)
- `image_stitch` — Screenshot Stitcher (vertical or horizontal multi-image)
- `image_contact_sheet` — Contact Sheet Generator (multi-image grid)
- `image_to_pdf` — Image-to-PDF (multi-image native `PdfDocument`)
- `image_bg_remove` — Background Removal (solid/white/green-screen chroma key to transparent PNG)

### PDF (`:tools:pdf` — 12 tools)
- `pdf_merge` — Merge PDF
- `pdf_split` — Split PDF (page range or every page separately)
- `pdf_rotate` — Rotate PDF
- `pdf_compress` — Compress PDF (re-encode at configurable DPI & JPEG quality)
- `pdf_to_images` — PDF to Images (PNG / JPEG)
- `images_to_pdf` — Images to PDF
- `pdf_extract_text` — Extract PDF Text
- `pdf_metadata` — PDF Metadata Viewer (inspect or strip metadata)
- `pdf_reorder` — Reorder PDF Pages
- `pdf_delete_pages` — Delete PDF Pages
- `pdf_watermark` — Add Watermark
- `pdf_page_count` — PDF Page Counter

### Developer (`:tools:developer` — 24 tools)
- `dev_json_format` — JSON Formatter
- `dev_json_validate` — JSON Validator
- `dev_json_minify` — JSON Minifier
- `dev_xml_format` — XML Formatter
- `dev_yaml_format` — YAML Formatter
- `dev_sql_format` — SQL Formatter
- `dev_html_format` — HTML Formatter
- `dev_css_format` — CSS Formatter
- `dev_js_format` — JavaScript Formatter
- `dev_base64_encode` — Base64 Encoder
- `dev_base64_decode` — Base64 Decoder
- `dev_url_encode` — URL Encoder
- `dev_url_decode` — URL Decoder
- `dev_jwt_decode` — JWT Decoder
- `dev_uuid` — UUID v4/v7 Generator
- `dev_regex` — Regex Tester
- `dev_hash` — Hash Generator (MD5, SHA-1, SHA-256, SHA-512)
- `dev_timestamp` — Timestamp / Unix Converter
- `dev_color_convert` — Color Converter (HEX / RGB / HSL / WCAG contrast)
- `dev_markdown_editor` — Markdown Editor
- `dev_diff` — Diff Checker
- `dev_http_builder` — HTTP Request Builder (offline cURL + optional live HTTP request)
- `dev_qr_gen` — QR Generator (ZXing PNG)
- `dev_password` — Password Generator (`SecureRandom`)

### Text (`:tools:text` — 13 tools)
- `text_word_count` — Word & Character Counter
- `text_case` — Case Converter
- `text_cleaner` — Text Cleaner
- `text_dedup` — Duplicate Line Remover
- `text_sort` — Text Sorter
- `text_reverse` — Text Reverser
- `text_reading_time` — Reading Time Calculator
- `text_lorem` — Lorem Ipsum Generator
- `text_markdown_convert` — Markdown Converter
- `text_html_to_text` — HTML-to-Text
- `text_extractor` — Text Extractor
- `text_find_replace` — Find and Replace
- `text_diff` — Text Diff

### Data (`:tools:data` — 9 tools)
- `data_csv_to_json` — CSV to JSON
- `data_json_to_csv` — JSON to CSV
- `data_csv_viewer` — CSV Viewer
- `data_csv_cleaner` — CSV Cleaner
- `data_csv_merge` — CSV Merger
- `data_csv_split` — CSV Splitter
- `data_json_viewer` — JSON Tree Explorer
- `data_validate` — Data Validation
- `data_sql_insert` — SQL INSERT Generator

### Audio (`:tools:audio` — 6 tools)
- `audio_trim` — Audio Trimmer (Media3)
- `audio_convert` — Audio Converter (WAV PCM / M4A AAC)
- `audio_metadata` — Audio Metadata Viewer
- `audio_speed` — Audio Speed Adjustment (Media3 Sonic)
- `audio_volume` — Audio Volume Adjustment (PCM DSP)
- `audio_waveform` — Audio Waveform Viewer (PNG renderer)

### Video (`:tools:video` — 7 tools)
- `video_compress` — Video Compressor (Media3 480p/720p/1080p)
- `video_trim` — Video Trimmer (Media3)
- `video_convert` — Video Converter (MP4 H.264 / H.265)
- `video_metadata` — Video Metadata Viewer
- `video_thumbnail` — Video Thumbnail Extractor
- `video_to_gif` — GIF Creator (GIF89a)
- `gif_frames` — GIF Frame Extractor (GIF89a)

### Utilities (`:tools:utilities` — 10 tools)
- `util_unit` — Unit Converter
- `util_temperature` — Temperature Converter
- `util_currency` — Currency Converter (offline math/reference rates + optional live FX sync)
- `util_percent` — Percentage Calculator
- `util_age` — Age Calculator
- `util_date` — Date Calculator
- `util_stopwatch` — Stopwatch & Timer (interactive panel)
- `util_qr_scan` — QR Scanner (CameraX + ZXing interactive panel)
- `util_calculator` — Calculator (interactive scientific expression panel)
- `util_rng` — Random Number Generator

### Files (`:tools:files` — 2 tools)
- `files_zip` — ZIP Creator & Extractor
- `files_inspector` — File Inspector & Checksum

## Planned / Experimental Scope

- **Offline OCR & Neural Subject Segmentation**: Not bundled in v1.0.0 to avoid multi-megabyte ML model bloat; Background Removal uses deterministic color/chroma segmentation.
- **Encrypted / Password-Protected PDF Unlocking**: Planned via PDFBox standard security handler in a future release.
- **Additional Reference Long-Tail Presets**: Social aspect-ratio templates, CSS/Design generators, and Finance calculators from the Jellykit reference are candidate future expansions using the existing `ZeltonTool` module pattern.
