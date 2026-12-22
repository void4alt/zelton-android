# Zelton Tool Catalogue

Every tool listed below has a complete native Android/Kotlin implementation registered in `ToolRegistry` (**200 total tools across 12 categories**).

## Implemented Tools (200)

### Image (`:tools:image` — 32 tools)
- `image_compress` — Image Compressor (JPEG / WebP quality slider & byte delta, batch-capable)
- `image_convert` — Image Converter (JPEG / PNG / WebP, batch-capable)
- `image_resize` — Image Resizer (custom dimensions with optional aspect lock, batch-capable)
- `image_crop` — Image Cropper (`image_crop_studio`: live aspect-ratio crop overlay `Free` / `1:1` / `4:3` / `16:9` / `9:16` & inset %)
- `image_rotate` — Image Rotator (90°, 180°, 270°, custom angle)
- `image_flip` — Image Flipper (horizontal, vertical, both)
- `image_filters` — Image Filters (`image_filters_studio`: live Compose `ColorFilter` preview for brightness, contrast & saturation)
- `image_grayscale` — Grayscale Converter
- `image_sepia` — Sepia Filter
- `image_watermark` — Watermark Creator (`image_watermark_studio`: live watermark overlay preview with opacity & placement, batch-capable)
- `image_metadata` — Image Metadata Viewer (EXIF viewer + optional metadata strip export, batch-capable)
- `image_color_extract` — Color Extractor (dominant HEX/RGB percentages)
- `image_palette` — Palette Generator (5-color visual swatch PNG)
- `image_pixelate` — Image Pixelator
- `image_blur` — Image Blur (adjustable box blur)
- `image_sharpen` — Image Sharpen (3×3 convolution)
- `image_meme` — Meme Generator (`image_meme_studio`: White/Dark caption boxes via `CaptionBoxRenderer` or classic outlined captions)
- `image_stitch` — Screenshot Stitcher (vertical or horizontal multi-image)
- `image_contact_sheet` — Contact Sheet Generator (multi-image grid)
- `image_to_pdf` — Image-to-PDF (multi-image native `PdfDocument`)
- `image_to_gif` — Image to GIF (`image_to_gif_studio`: 2–50 reorderable frames, aspect fit, Floyd-Steinberg dither, boomerang/loop & White/Dark caption box)
- `image_bg_remove` — Background Removal (solid/white/green-screen chroma key to transparent PNG)
- `image_handwriting_preview` — Handwriting Font Previewer (render notes on lined/cream paper PNG)
- `image_signature_creator` — Signature Creator (`signature_pad` canvas to transparent PNG / SVG)
- `image_id_photo` — ID Photo Maker (35×45 mm, College ID, Admit Card at 300 DPI)
- `image_passport_photo` — Passport Photo Resizer (US 2×2 in, India/Schengen/UK 35×45 mm & 4×6 print sheets)
- `image_dpi_calc` — Image DPI Calculator (print size ↔ pixel dimensions)
- `image_aspect_ratio` — Image Aspect Ratio Calculator (ratio reduction & scaled dimensions)
- `image_favicon_gen` — Favicon Generator (16, 32, 48, 180 & 192px PNGs + ICO, batch-capable)
- `image_app_icon_gen` — App Icon Generator (Android mdpi..xxxhdpi & Play Store 512px PNGs, batch-capable)
- `image_social_resizer` — Social Media Post Resizer (Instagram, YouTube Thumbnail, LinkedIn & X presets)
- `image_certificate_gen` — Certificate Generator (landscape achievement certificate in PDF & PNG)

### PDF (`:tools:pdf` — 18 tools)
- `pdf_merge` — Merge PDF
- `pdf_split` — Split PDF (`pdf_workbench` visual `PdfRenderer` page selector: page range or every page separately)
- `pdf_rotate` — Rotate PDF
- `pdf_compress` — Compress PDF (re-encode at configurable DPI & JPEG quality)
- `pdf_to_images` — PDF to Images (PNG / JPEG)
- `images_to_pdf` — Images to PDF
- `pdf_extract_text` — Extract PDF Text
- `pdf_metadata` — PDF Metadata Viewer (inspect or strip metadata)
- `pdf_reorder` — Reorder PDF Pages (`pdf_workbench` visual thumbnail page reorder)
- `pdf_delete_pages` — Delete PDF Pages (`pdf_workbench` visual thumbnail page deletion)
- `pdf_watermark` — Add Watermark
- `pdf_page_count` — PDF Page Counter
- `pdf_page_numbers` — PDF Page Number Adder (customizable page numbering across pages)
- `pdf_protect` — PDF Password Protection (local AES-128 encryption)
- `pdf_unlock` — PDF Password Unlocker (decrypt authorized password-protected PDFs)
- `pdf_text_search` — PDF Text Search (keyword search with matching page numbers & lines)
- `pdf_page_size` — PDF Page Size Converter (resize to A4, Letter, Legal or A5)
- `pdf_compare` — PDF Comparison Tool (page-by-page diff for added, removed or changed text)

### Documents (`:tools:documents` — 6 tools)
- `doc_docx_to_pdf` — Word (DOCX) to PDF (ECMA-376 OOXML parser to paginated PDF)
- `doc_pdf_to_docx` — PDF to Word (DOCX) (extract PDF page text into editable `.docx`)
- `doc_resume_builder` — Resume / CV Builder (ATS-friendly Resume PDF & text copy)
- `doc_cover_letter` — Cover Letter Generator (tailored cover letter with PDF/TXT export)
- `doc_citation_gen` — Citation Generator (APA 7, MLA 9, Chicago 17, IEEE & Harvard)
- `doc_bibliography_gen` — Bibliography Generator (sorted multi-source APA/MLA/Chicago/IEEE/Harvard or BibTeX)

### Developer (`:tools:developer` — 39 tools)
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
- `dev_regex` — Regex Tester (`dev_pro_studio`: live match-span highlighting & capture groups table)
- `dev_hash` — Hash Generator (MD5, SHA-1, SHA-256, SHA-512)
- `dev_timestamp` — Timestamp / Unix Converter
- `dev_color_convert` — Color Converter (`dev_pro_studio`: live swatch, RGB/HSL sliders & WCAG AA/AAA contrast badges)
- `dev_markdown_editor` — Markdown Editor
- `dev_diff` — Diff Checker (`dev_pro_studio`: colorized `+`/`-` diff lines)
- `dev_http_builder` — HTTP Request Builder (offline cURL + optional live HTTP request)
- `dev_qr_gen` — QR Generator (ZXing PNG)
- `dev_password` — Password Generator (`SecureRandom`)
- `dev_html_preview` — HTML Preview Editor (`html_preview` sandboxed WebView live renderer)
- `dev_css_gradient` — CSS Gradient Generator (linear, radial & conic multi-stop CSS)
- `dev_css_shadow` — CSS Box Shadow Generator (layered box-shadow CSS)
- `dev_css_flexbox` — CSS Flexbox Generator (`display:flex` layout CSS)
- `dev_css_grid` — CSS Grid Generator (CSS Grid columns, rows, auto-fit & gaps)
- `dev_svg_optimizer` — SVG Optimizer (minify SVG & strip `<script>` / event XSS vectors)
- `dev_svg_to_png` — SVG to PNG Converter (offline SVG rasterizer to PNG)
- `dev_js_playground` — JavaScript Playground (`js_playground` sandboxed WebView + console capture)
- `dev_python_playground` — Python Playground (`PythonSubsetVm` offline Python 3 interpreter)
- `dev_sql_playground` — SQL Query Playground (`sql_playground` in-memory SQLite with preloaded tables)
- `dev_cron_gen` — Cron Expression Generator (validate 5-field UNIX cron & preview next runs)
- `dev_ip_info` — IP Address Info (IPv4/IPv6 classification, binary & PTR)
- `dev_ipv4_subnet` — IPv4 Subnet Calculator (CIDR network, broadcast, netmask & host range)
- `dev_port_ref` — Network Port Reference (offline TCP/UDP port & protocol reference)
- `dev_markdown_table` — Markdown Table Generator (CSV/TSV/pipe rows to Markdown table)

### Student (`:tools:student` — 25 tools)
- `student_gpa` — GPA Calculator (credit-weighted US 4.0 / 10-point GPA)
- `student_cgpa` — CGPA Calculator (cumulative CGPA & university % formulas)
- `student_sgpa` — SGPA Calculator (semester GPA from credits & grade points)
- `student_pct_to_cgpa` — Percentage ↔ CGPA Converter (CBSE, MU/SPPU, 10-point & US 4.0)
- `student_marks_pct` — Marks Percentage Calculator (Practical/Internal splits, Maharashtra HSC & MHT-CET/JEE helpers)
- `student_exam_grade` — Exam Grade Calculator (weighted grade, US/UK/ECTS/India & needed final score)
- `student_attendance` — Attendance Calculator (current %, safe skips & required classes)
- `student_req_attendance` — Required Attendance Calculator (remaining semester lecture planner)
- `student_timetable` — Study Timetable Generator (balanced daily & weekly schedules)
- `student_planner` — Study Planner (syllabus breakdown into daily revision milestones)
- `student_pomodoro` — Pomodoro Study Timer (`pomodoro_timer` 25/5/15 cycles & session counter)
- `student_exam_countdown` — Exam Countdown (days, weeks & study hours remaining)
- `student_assignment_tracker` — Assignment Deadline Tracker (urgency, due date & status ranking)
- `student_flashcard_creator` — Flashcard Creator (Q&A deck formatter from notes)
- `student_flashcard_quiz` — Flashcard Quiz (`flashcard_quiz` flip-card session with Room-saved decks)
- `student_mcq_quiz` — Multiple Choice Quiz Generator (shuffled MCQ practice tests & answer keys)
- `student_random_question` — Random Question Generator (randomized viva & practice questions)
- `student_formula_sheet` — Formula Sheet Creator (Calculus, Physics, Chemistry, CS & custom sheets)
- `student_sci_calc` — Scientific & STEM Calculator (expressions, Bin/Oct/Dec/Hex, derivatives, integrals & stats)
- `student_matrix_calc` — Matrix Calculator (determinant, inverse, transpose, add, subtract & multiply)
- `student_equation_solver` — Equation Solver (1-var linear, 2×2 / 3×3 Gaussian elimination & derivatives)
- `student_quadratic` — Quadratic Equation Solver (discriminant, real/complex roots & vertex)
- `student_physics_units` — Physics Unit Converter (Force, Energy, Pressure, Power, Frequency & Wavelength)
- `student_chemistry_molarity` — Chemistry Molarity Calculator (Molarity, moles, solute mass & `C1V1 = C2V2`)
- `student_periodic_table` — Periodic Table Explorer (all 118 elements with mass, config & group)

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

### Data (`:tools:data` — 19 tools)
- `data_csv_to_json` — CSV to JSON
- `data_json_to_csv` — JSON to CSV
- `data_csv_viewer` — CSV Viewer
- `data_csv_cleaner` — CSV Cleaner
- `data_csv_merge` — CSV Merger
- `data_csv_split` — CSV Splitter
- `data_json_viewer` — JSON Tree Explorer
- `data_validate` — Data Validation
- `data_sql_insert` — SQL INSERT Generator
- `data_excel_to_json` — Excel (XLSX) to JSON (offline `.xlsx` parser via `OoxmlXlsxCodec`)
- `data_json_to_excel` — JSON to Excel (XLSX) (real `.xlsx` workbook writer)
- `data_excel_to_csv` — Excel (XLSX) to CSV (`.xlsx` worksheet rows to RFC-4180 CSV)
- `data_tsv_to_csv` — TSV to CSV Converter
- `data_formula_helper` — Spreadsheet Formula Helper (Excel & Google Sheets syntax reference)
- `data_duplicate_finder` — Duplicate Data Finder (duplicate rows or key values in CSV)
- `data_anonymizer` — PII Data Anonymizer (mask emails, phones, Aadhaar, PAN, SSN & cards)
- `data_random_dataset` — Random Dataset Generator (synthetic CSV or JSON datasets)
- `data_column_stats` — Column Statistics Calculator (count, nulls, unique, min, max, mean & std dev)
- `data_chart_gen` — Data Visualization Generator (Bar, Line or Pie chart PNG from CSV)

### Audio (`:tools:audio` — 10 tools)
- `audio_trim` — Audio Trimmer (`media_trim_studio`: PCM amplitude waveform scrubber & live playback preview)
- `audio_convert` — Audio Converter (WAV PCM / M4A AAC)
- `audio_metadata` — Audio Metadata Viewer
- `audio_speed` — Audio Speed Adjustment (Media3 Sonic)
- `audio_volume` — Audio Volume Adjustment (PCM DSP)
- `audio_waveform` — Audio Waveform Viewer (PNG renderer)
- `audio_recorder` — Audio Recorder (`audio_recorder` mic capture with live waveform & WAV save)
- `audio_voice_export` — Voice Recorder Export (M4A AAC / 16-bit WAV PCM)
- `audio_fade` — Audio Fade In / Out (envelope DSP to WAV)
- `audio_silence_remover` — Audio Silence Remover (trim quiet pauses locally)

### Video (`:tools:video` — 10 tools)
- `video_compress` — Video Compressor (Media3 480p/720p/1080p)
- `video_trim` — Video Trimmer (`media_trim_studio`: filmstrip thumbnail scrubber)
- `video_convert` — Video Converter (MP4 H.264 / H.265)
- `video_metadata` — Video Metadata Viewer
- `video_thumbnail` — Video Thumbnail Extractor
- `video_to_gif` — Video to GIF (`video_to_gif_studio`: filmstrip scrubber, speed/FPS/width, Floyd-Steinberg dither, boomerang/loop & White/Dark caption box)
- `gif_frames` — GIF Frame Extractor (GIF89a)
- `video_subtitle_extractor` — Video Subtitle Extractor (embedded timed-text / SRT / WebVTT tracks)
- `video_frame_capture` — Video Frame Capture (full-resolution PNG stills at exact seconds)
- `video_aspect_ratio` — Video Aspect Ratio Converter (16:9, 9:16 Reels/Shorts, 1:1 Square, 4:5 Portrait)

### GPS & Geo (`:tools:gps` — 6 tools)
- `gps_geotag_live` — GPS Geotag Photo Studio (Live) (`gps_geotag_studio` Mode 1: Live GPS + Camera/Gallery + EXIF read-back)
- `gps_geotag_custom` — Custom Location Geotagger (`gps_geotag_studio` Mode 2 & 3: Custom Map/City search + Existing EXIF editor & GPS strip)
- `gps_coord_convert` — GPS Coordinate Converter (Decimal Degrees, DMS, DDM & UTM)
- `gps_distance` — GPS Distance Calculator (Haversine km/mi/nm & compass bearing)
- `gps_location_qr` — Location QR Code Generator (`geo:` URI, Google Maps & OpenStreetMap QR PNG)
- `gps_exif_viewer` — Photo EXIF & GPS Viewer (inspect EXIF/GPS & optionally strip GPS)

### Utilities (`:tools:utilities` — 15 tools)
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
- `util_world_clock` — World Clock (offline global city times & UTC offsets)
- `util_timezone_convert` — Time Zone Converter (DST-aware IANA time zone conversion)
- `util_loan_emi` — Loan EMI Calculator (EMI, total interest & amortization schedule)
- `util_simple_interest` — Simple Interest Calculator (interest, maturity & annual breakdown)
- `util_compound_interest` — Compound Interest Calculator (compounding frequency & yearly growth)

### Files (`:tools:files` — 7 tools)
- `files_zip` — ZIP Creator & Extractor
- `files_inspector` — File Inspector & Checksum
- `files_sha256_verify` — SHA-256 File Verifier (verify against trusted SHA-256/SHA-512 hash)
- `files_duplicate_finder` — File Duplicate Finder (group identical files via SHA-256, batch-capable)
- `files_type_detector` — File Type Detector (magic-byte header inspection & extension check)
- `files_qr_reader` — QR Code Reader from Image (batch decode QR/barcodes from images, batch-capable)
- `files_secure_token` — Secure Random Token Generator (API tokens, Base64URL keys, hex & passphrases)

## Studio Workflows & Enhancements

- **Student Hub (`HubScreens.kt`)**: Dedicated screen accessible from Home (`hub/student`) with tool search, Room-backed deadline/exam/timetable quick tracker (`student_items`), all 25 Student tools, and academic writing/citation shortcuts.
- **Developer Center (`HubScreens.kt`)**: Dedicated screen accessible from Home (`hub/developer`) grouping sandboxed playgrounds (`dev_html_preview`, `dev_js_playground`, `dev_python_playground`, `dev_sql_playground`), CSS & SVG visual generators, and all 39 Developer tools.
- **GPS Geotag Studio (`GpsGeotagStudioPanel.kt`)**: Flagship 3-mode studio (`1. Live GPS`, `2. Custom Map`, `3. EXIF Editor`) supporting camera/gallery import, explicit confirmation, non-JPEG-to-JPEG EXIF conversion, offline city index + optional OpenStreetMap Nominatim/Leaflet when online, GPS tag stripping, and EXIF read-back verification.
- **Interactive Media, Image, PDF & Dev Studios**:
  - `GifStudioPanels.kt`: `VideoToGifStudioPanel` (`video_to_gif_studio`) & `ImageToGifStudioPanel` (`image_to_gif_studio`) with filmstrip/frame-queue controls, Floyd-Steinberg dithering, Boomerang/Loop modes, native `coil-gif` playback, and `CaptionBoxRenderer` White/Dark caption box WYSIWYG preview.
  - `ImageStudioPanels.kt`: `ImageMemeCaptionStudioPanel` (`image_meme_studio` with White/Dark caption box or Classic Meme), `ImageCropStudioPanel` (`image_crop_studio`), `ImageFiltersStudioPanel` (`image_filters_studio`), and `ImageWatermarkStudioPanel` (`image_watermark_studio`).
  - `PdfWorkbenchPanel.kt`: `PdfWorkbenchPanel` (`pdf_workbench`) visual `PdfRenderer` thumbnail selector/reorderer for `pdf_split`, `pdf_delete_pages`, and `pdf_reorder`.
  - `MediaScrubberPanels.kt`: `MediaTrimStudioPanel` (`media_trim_studio`) for `audio_trim` and `video_trim`.
  - `DevProStudioPanels.kt`: `DevProStudioPanel` (`dev_pro_studio`) for `dev_regex`, `dev_diff`, and `dev_color_convert`.
- **Part 10 Studio & UX Enhancements**:
  - `OutputFileViewerDialog` to inspect generated images (including animated GIF playback with frame count badge & Play/Pause toggle), multi-page PDFs, ZIP entries, CSV tables, code/text, audio, video, and binary SHA-256/hex dumps before saving.
  - **Extract to New Folder** / **Save All to New Folder** (`SafFileHelper.saveFilesToNewFolder`) and **Download All as ZIP** (`SafFileHelper.createZipArchiveFromGeneratedFiles`).
  - Global `Ctrl+K` / `Cmd+K` Quick Search command dialog (`QuickSearchCommandDialog`), Tool Info bottom sheet (`usageGuide`, `supportedFormatsLabel`, `relatedToolIds`), and multi-file `supportsBatch` execution.

## Planned / Experimental Scope

- **Offline OCR & Neural Subject Segmentation**: Not bundled to avoid multi-megabyte ML model bloat; Background Removal uses deterministic color/chroma segmentation.
