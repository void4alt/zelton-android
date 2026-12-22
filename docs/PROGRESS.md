# Zelton Implementation Progress

Status legend: `Not started` | `In progress` | `Implemented` | `Tested` | `Verified`

Summary: **200 implemented tools** across **12 categories**, upgraded in **v2.3.0** with `SmartPayloadParser` (URL/Wi-Fi/Email/Phone/SMS/Geo/UPI/vCard/JSON actions with confirmation prompt before opening external links) and dedicated Pro Studio panels (`QrProStudioPanel`, `DevNetworkCryptoStudios`, `MediaDocumentWorkbenches`, `DataTextStudentStudios`, `FilesAndFinanceStudios`). Verified via `:core:testDebugUnitTest` (`22/22`), `:tools:utilities:testDebugUnitTest` (`7/7`), `:tools:files:testDebugUnitTest` (`7/7`), `:tools:developer:testDebugUnitTest`, `:feature:tool:compileDebugKotlin`, `:app:testDebugUnitTest` (`27/27`, `0` skipped, `0` failed), `:app:lintDebug` (`0` errors, `98` warnings), `:app:assembleDebug` (`35M`), and Android 15 `emulator-5554` visual spot-checks (`v23_home`, `v23_qr_scanner`, `v23_qr_generator`). Optional live HTTP send in `dev_http_builder`, optional live FX sync in `util_currency`, optional live OSM/Nominatim map tiles in `gps_geotag_custom`, live mic hardware capture in `audio_recorder`, and physical CameraX viewfinder in `util_qr_scan` are noted below.

| Category | Tool ID | Tool Name | Status | Notes |
|---|---|---|---|---|
| Image | `image_compress` | Image Compressor | Verified | `ImageToolsTest` |
| Image | `image_convert` | Image Converter | Verified | `ImageToolsTest` |
| Image | `image_resize` | Image Resizer | Verified | `ImageToolsTest` |
| Image | `image_crop` | Image Cropper | Verified | `ImageToolsTest` + `ImageCropStudioPanel` (`image_crop_studio`); visually verified on Android 15 |
| Image | `image_rotate` | Image Rotator | Verified | `ImageToolsTest` |
| Image | `image_flip` | Image Flipper | Verified | `ImageToolsTest` |
| Image | `image_filters` | Image Filters | Verified | `ImageToolsTest` + `ImageFiltersStudioPanel` (`image_filters_studio`); visually verified on Android 15 |
| Image | `image_grayscale` | Grayscale Converter | Verified | `ImageToolsTest` |
| Image | `image_sepia` | Sepia Filter | Verified | `ImageToolsTest` |
| Image | `image_watermark` | Watermark Creator | Verified | `ImageToolsTest` + `ImageWatermarkStudioPanel` (`image_watermark_studio`); `AllToolsInstrumentationTest` (Android 15) |
| Image | `image_metadata` | Image Metadata Viewer | Verified | `ImageToolsTest` |
| Image | `image_color_extract` | Color Extractor | Verified | `ImageToolsTest` |
| Image | `image_palette` | Palette Generator | Verified | `ImageToolsTest` |
| Image | `image_pixelate` | Image Pixelator | Verified | `ImageToolsTest` |
| Image | `image_blur` | Image Blur | Verified | `ImageToolsTest` |
| Image | `image_sharpen` | Image Sharpen | Verified | `ImageToolsTest` |
| Image | `image_meme` | Meme Generator | Verified | `ImageToolsTest` + `CaptionBoxRenderer` + `ImageMemeCaptionStudioPanel` (`image_meme_studio`); visually verified on Android 15 |
| Image | `image_stitch` | Screenshot Stitcher | Verified | `ImageToolsTest` |
| Image | `image_contact_sheet` | Contact Sheet Generator | Verified | `ImageToolsTest` |
| Image | `image_to_pdf` | Image-to-PDF | Verified | `ImageToolsTest` |
| Image | `image_to_gif` | Image to GIF | Verified | `ImageExtraTools` + `GifCodec` + `CaptionBoxRenderer` + `ImageToGifStudioPanel` (`image_to_gif_studio`); `ImageToolsTest`, `TwoHundredToolRegistryTest`, visually verified on Android 15 |
| Image | `image_bg_remove` | Background Removal | Verified | `ImageToolsTest` |
| Image | `image_handwriting_preview` | Handwriting Font Previewer | Verified | `ImageExtraTools`; `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Image | `image_signature_creator` | Signature Creator | Verified | `ImageExtraTools` + `SignaturePadPanel` (`signature_pad`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Image | `image_id_photo` | ID Photo Maker | Verified | `ImageExtraTools`; `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Image | `image_passport_photo` | Passport Photo Resizer | Verified | `ImageExtraTools`; `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Image | `image_dpi_calc` | Image DPI Calculator | Verified | `ImageExtraTools`; `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Image | `image_aspect_ratio` | Image Aspect Ratio Calculator | Verified | `ImageExtraTools`; `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Image | `image_favicon_gen` | Favicon Generator | Verified | `ImageExtraTools`; `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Image | `image_app_icon_gen` | App Icon Generator | Verified | `ImageExtraTools`; `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Image | `image_social_resizer` | Social Media Post Resizer | Verified | `ImageExtraTools`; `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Image | `image_certificate_gen` | Certificate Generator | Verified | `ImageExtraTools`; `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| PDF | `pdf_merge` | Merge PDF | Verified | `PdfToolsTest` |
| PDF | `pdf_split` | Split PDF | Verified | `PdfToolsTest` + `PdfWorkbenchPanel` (`pdf_workbench`); visually verified on Android 15 |
| PDF | `pdf_rotate` | Rotate PDF | Verified | `PdfToolsTest` |
| PDF | `pdf_compress` | Compress PDF | Verified | `PdfToolsTest` |
| PDF | `pdf_to_images` | PDF to Images | Verified | `PdfToolsTest` |
| PDF | `images_to_pdf` | Images to PDF | Verified | `PdfToolsTest` |
| PDF | `pdf_extract_text` | Extract PDF Text | Verified | `PdfToolsTest` |
| PDF | `pdf_metadata` | PDF Metadata Viewer | Verified | `PdfToolsTest` |
| PDF | `pdf_reorder` | Reorder PDF Pages | Verified | `PdfToolsTest` + `PdfWorkbenchPanel` (`pdf_workbench`); `AllToolsInstrumentationTest` (Android 15) |
| PDF | `pdf_delete_pages` | Delete PDF Pages | Verified | `PdfToolsTest` + `PdfWorkbenchPanel` (`pdf_workbench`); `AllToolsInstrumentationTest` (Android 15) |
| PDF | `pdf_watermark` | Add Watermark | Verified | `PdfToolsTest` |
| PDF | `pdf_page_count` | PDF Page Counter | Verified | `PdfToolsTest` |
| PDF | `pdf_page_numbers` | PDF Page Number Adder | Verified | `PdfExtraTools`; `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| PDF | `pdf_protect` | PDF Password Protection | Verified | `PdfExtraTools` (AES-128 encryption); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| PDF | `pdf_unlock` | PDF Password Unlocker | Verified | `PdfExtraTools`; `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| PDF | `pdf_text_search` | PDF Text Search | Verified | `PdfExtraTools`; `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| PDF | `pdf_page_size` | PDF Page Size Converter | Verified | `PdfExtraTools`; `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| PDF | `pdf_compare` | PDF Comparison Tool | Verified | `PdfExtraTools`; `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Documents | `doc_docx_to_pdf` | Word (DOCX) to PDF | Verified | `DocumentTools` + `OoxmlDocxCodec` (`DocumentToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Documents | `doc_pdf_to_docx` | PDF to Word (DOCX) | Verified | `DocumentTools` + `OoxmlDocxCodec` (`DocumentToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Documents | `doc_resume_builder` | Resume / CV Builder | Verified | `DocumentTools` (`DocumentToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Documents | `doc_cover_letter` | Cover Letter Generator | Verified | `DocumentTools` (`DocumentToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Documents | `doc_citation_gen` | Citation Generator | Verified | `DocumentTools` (`DocumentToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Documents | `doc_bibliography_gen` | Bibliography Generator | Verified | `DocumentTools` (`DocumentToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Developer | `dev_json_format` | JSON Formatter | Verified | `DeveloperToolsTest`, `ZeltonAppTest` |
| Developer | `dev_json_validate` | JSON Validator | Verified | `DeveloperToolsTest` |
| Developer | `dev_json_minify` | JSON Minifier | Verified | `DeveloperToolsTest` |
| Developer | `dev_xml_format` | XML Formatter | Verified | `DeveloperToolsTest` |
| Developer | `dev_yaml_format` | YAML Formatter | Verified | `DeveloperToolsTest` |
| Developer | `dev_sql_format` | SQL Formatter | Verified | `DeveloperToolsTest` |
| Developer | `dev_html_format` | HTML Formatter | Verified | `DeveloperToolsTest` |
| Developer | `dev_css_format` | CSS Formatter | Verified | `DeveloperToolsTest` |
| Developer | `dev_js_format` | JavaScript Formatter | Verified | `DeveloperToolsTest` |
| Developer | `dev_base64_encode` | Base64 Encoder | Verified | `DeveloperToolsTest` |
| Developer | `dev_base64_decode` | Base64 Decoder | Verified | `DeveloperToolsTest` |
| Developer | `dev_url_encode` | URL Encoder | Verified | `DeveloperToolsTest` |
| Developer | `dev_url_decode` | URL Decoder | Verified | `DeveloperToolsTest` |
| Developer | `dev_jwt_decode` | JWT Decoder | Verified | `DeveloperToolsTest` |
| Developer | `dev_uuid` | UUID v4/v7 Generator | Verified | `DeveloperToolsTest` |
| Developer | `dev_regex` | Regex Tester | Verified | `DeveloperToolsTest` + `DevProStudioPanel` (`dev_pro_studio`); visually verified on Android 15 |
| Developer | `dev_hash` | Hash Generator | Verified | `DeveloperToolsTest` |
| Developer | `dev_timestamp` | Timestamp / Unix Converter | Verified | `DeveloperToolsTest` |
| Developer | `dev_color_convert` | Color Converter | Verified | `DeveloperToolsTest` + `DevProStudioPanel` (`dev_pro_studio`); visually verified on Android 15 |
| Developer | `dev_markdown_editor` | Markdown Editor | Verified | `DeveloperToolsTest` |
| Developer | `dev_diff` | Diff Checker | Verified | `DeveloperToolsTest` + `DevProStudioPanel` (`dev_pro_studio`); visually verified on Android 15 |
| Developer | `dev_http_builder` | HTTP Request Builder | Verified | Offline cURL verified in `DeveloperToolsTest`; live send requires network |
| Developer | `dev_qr_gen` | QR Generator | Verified | `DeveloperToolsTest` |
| Developer | `dev_password` | Password Generator | Verified | `DeveloperToolsTest` |
| Developer | `dev_html_preview` | HTML Preview Editor | Verified | `DevExtraTools` + `HtmlPreviewPanel` (`html_preview`), `DeveloperExtraToolsTest`; `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Developer | `dev_css_gradient` | CSS Gradient Generator | Verified | `DevExtraTools` (`DeveloperExtraToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Developer | `dev_css_shadow` | CSS Box Shadow Generator | Verified | `DevExtraTools` (`DeveloperExtraToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Developer | `dev_css_flexbox` | CSS Flexbox Generator | Verified | `DevExtraTools` (`DeveloperExtraToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Developer | `dev_css_grid` | CSS Grid Generator | Verified | `DevExtraTools` (`DeveloperExtraToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Developer | `dev_svg_optimizer` | SVG Optimizer | Verified | `DevExtraTools` + `SvgEngine` (`DeveloperExtraToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Developer | `dev_svg_to_png` | SVG to PNG Converter | Verified | `DevExtraTools` + `SvgEngine` (`DeveloperExtraToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Developer | `dev_js_playground` | JavaScript Playground | Verified | `DevExtraTools` + `JsPlaygroundPanel` (`js_playground`), `DeveloperExtraToolsTest`; `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Developer | `dev_python_playground` | Python Playground | Verified | `DevExtraTools` + `PythonSubsetVm` (`DeveloperExtraToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Developer | `dev_sql_playground` | SQL Query Playground | Verified | `DevExtraTools` + `SqlPlaygroundPanel` (`sql_playground`), `DeveloperExtraToolsTest`; `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Developer | `dev_cron_gen` | Cron Expression Generator | Verified | `DevExtraTools` (`DeveloperExtraToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Developer | `dev_ip_info` | IP Address Info | Verified | `DevExtraTools` (`DeveloperExtraToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Developer | `dev_ipv4_subnet` | IPv4 Subnet Calculator | Verified | `DevExtraTools` (`DeveloperExtraToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Developer | `dev_port_ref` | Network Port Reference | Verified | `DevExtraTools` (`DeveloperExtraToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Developer | `dev_markdown_table` | Markdown Table Generator | Verified | `DevExtraTools` (`DeveloperExtraToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Student | `student_gpa` | GPA Calculator | Verified | `StudentTools` (`StudentToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Student | `student_cgpa` | CGPA Calculator | Verified | `StudentTools` (`StudentToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Student | `student_sgpa` | SGPA Calculator | Verified | `StudentTools` (`StudentToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Student | `student_pct_to_cgpa` | Percentage ↔ CGPA Converter | Verified | `StudentTools` (`StudentToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Student | `student_marks_pct` | Marks Percentage Calculator | Verified | `StudentTools` (`StudentToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Student | `student_exam_grade` | Exam Grade Calculator | Verified | `StudentTools` (`StudentToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Student | `student_attendance` | Attendance Calculator | Verified | `StudentTools` (`StudentToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Student | `student_req_attendance` | Required Attendance Calculator | Verified | `StudentTools` (`StudentToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Student | `student_timetable` | Study Timetable Generator | Verified | `StudentTools` (`StudentToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Student | `student_planner` | Study Planner | Verified | `StudentTools` (`StudentToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Student | `student_pomodoro` | Pomodoro Study Timer | Verified | `StudentTools` + `PomodoroPanel` (`pomodoro_timer`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Student | `student_exam_countdown` | Exam Countdown | Verified | `StudentTools` (`StudentToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Student | `student_assignment_tracker` | Assignment Deadline Tracker | Verified | `StudentTools` (`StudentToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Student | `student_flashcard_creator` | Flashcard Creator | Verified | `StudentTools` (`StudentToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Student | `student_flashcard_quiz` | Flashcard Quiz | Verified | `StudentTools` + `FlashcardQuizPanel` (`flashcard_quiz`, Room `student_items`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Student | `student_mcq_quiz` | Multiple Choice Quiz Generator | Verified | `StudentTools` (`StudentToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Student | `student_random_question` | Random Question Generator | Verified | `StudentTools` (`StudentToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Student | `student_formula_sheet` | Formula Sheet Creator | Verified | `StudentTools` (`StudentToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Student | `student_sci_calc` | Scientific & STEM Calculator | Verified | `StudentTools` + `StudentMathEngine` (`StudentToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Student | `student_matrix_calc` | Matrix Calculator | Verified | `StudentTools` + `StudentMathEngine` (`StudentToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Student | `student_equation_solver` | Equation Solver | Verified | `StudentTools` + `StudentMathEngine` (`StudentToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Student | `student_quadratic` | Quadratic Equation Solver | Verified | `StudentTools` + `StudentMathEngine` (`StudentToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Student | `student_physics_units` | Physics Unit Converter | Verified | `StudentTools` (`StudentToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Student | `student_chemistry_molarity` | Chemistry Molarity Calculator | Verified | `StudentTools` (`StudentToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Student | `student_periodic_table` | Periodic Table Explorer | Verified | `StudentTools` + `PeriodicTableData` (`StudentToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Text | `text_word_count` | Word & Character Counter | Verified | `TextToolsTest` |
| Text | `text_case` | Case Converter | Verified | `TextToolsTest` |
| Text | `text_cleaner` | Text Cleaner | Verified | `TextToolsTest` |
| Text | `text_dedup` | Duplicate Line Remover | Verified | `TextToolsTest` |
| Text | `text_sort` | Text Sorter | Verified | `TextToolsTest` |
| Text | `text_reverse` | Text Reverser | Verified | `TextToolsTest` |
| Text | `text_reading_time` | Reading Time Calculator | Verified | `TextToolsTest` |
| Text | `text_lorem` | Lorem Ipsum Generator | Verified | `TextToolsTest` |
| Text | `text_markdown_convert` | Markdown Converter | Verified | `TextToolsTest` |
| Text | `text_html_to_text` | HTML-to-Text | Verified | `TextToolsTest` |
| Text | `text_extractor` | Text Extractor | Verified | `TextToolsTest` |
| Text | `text_find_replace` | Find and Replace | Verified | `TextToolsTest` |
| Text | `text_diff` | Text Diff | Verified | `TextToolsTest` |
| Data | `data_csv_to_json` | CSV to JSON | Verified | `DataToolsTest` |
| Data | `data_json_to_csv` | JSON to CSV | Verified | `DataToolsTest` |
| Data | `data_csv_viewer` | CSV Viewer | Verified | `DataToolsTest` |
| Data | `data_csv_cleaner` | CSV Cleaner | Verified | `DataToolsTest` |
| Data | `data_csv_merge` | CSV Merger | Verified | `DataToolsTest` |
| Data | `data_csv_split` | CSV Splitter | Verified | `DataToolsTest` |
| Data | `data_json_viewer` | JSON Tree Explorer | Verified | `DataToolsTest` |
| Data | `data_validate` | Data Validation | Verified | `DataToolsTest` |
| Data | `data_sql_insert` | SQL INSERT Generator | Verified | `DataToolsTest` |
| Data | `data_excel_to_json` | Excel (XLSX) to JSON | Verified | `DataExtraTools` + `OoxmlXlsxCodec` (`DataExtraToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Data | `data_json_to_excel` | JSON to Excel (XLSX) | Verified | `DataExtraTools` + `OoxmlXlsxCodec` (`DataExtraToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Data | `data_excel_to_csv` | Excel (XLSX) to CSV | Verified | `DataExtraTools` + `OoxmlXlsxCodec` (`DataExtraToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Data | `data_tsv_to_csv` | TSV to CSV Converter | Verified | `DataExtraTools` (`DataExtraToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Data | `data_formula_helper` | Spreadsheet Formula Helper | Verified | `DataExtraTools` (`DataExtraToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Data | `data_duplicate_finder` | Duplicate Data Finder | Verified | `DataExtraTools` (`DataExtraToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Data | `data_anonymizer` | PII Data Anonymizer | Verified | `DataExtraTools` (`DataExtraToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Data | `data_random_dataset` | Random Dataset Generator | Verified | `DataExtraTools` (`DataExtraToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Data | `data_column_stats` | Column Statistics Calculator | Verified | `DataExtraTools` (`DataExtraToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Data | `data_chart_gen` | Data Visualization Generator | Verified | `DataExtraTools` (`DataExtraToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Audio | `audio_trim` | Audio Trimmer | Verified | `AudioToolsTest` + `MediaTrimStudioPanel` (`media_trim_studio`); visually verified on Android 15 |
| Audio | `audio_convert` | Audio Converter | Verified | `AudioToolsTest` + live `emulator-5554` MediaCodec/WAV execution (`AllToolsInstrumentationTest`) |
| Audio | `audio_metadata` | Audio Metadata Viewer | Verified | `AudioToolsTest` + live `emulator-5554` `MediaMetadataRetriever` (`AllToolsInstrumentationTest`) |
| Audio | `audio_speed` | Audio Speed Adjustment | Verified | `AudioToolsTest` + live `emulator-5554` Media3/Sonic execution (`AllToolsInstrumentationTest`) |
| Audio | `audio_volume` | Audio Volume Adjustment | Verified | `AudioToolsTest` + live `emulator-5554` MediaCodec PCM DSP (`AllToolsInstrumentationTest`) |
| Audio | `audio_waveform` | Audio Waveform Viewer | Verified | `AudioToolsTest` + live `emulator-5554` MediaCodec PCM decode (`AllToolsInstrumentationTest`) |
| Audio | `audio_recorder` | Audio Recorder | Verified | `AudioTools` + `AudioRecorderPanel` (`audio_recorder`, live mic requires hardware/permission); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Audio | `audio_voice_export` | Voice Recorder Export | Verified | `AudioExtraTools`; `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Audio | `audio_fade` | Audio Fade In / Out | Verified | `AudioExtraTools`; `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Audio | `audio_silence_remover` | Audio Silence Remover | Verified | `AudioExtraTools`; `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Video | `video_compress` | Video Compressor | Verified | `VideoToolsTest` + live `emulator-5554` Media3/MediaCodec execution (`AllToolsInstrumentationTest`) |
| Video | `video_trim` | Video Trimmer | Verified | `VideoToolsTest` + `MediaTrimStudioPanel` (`media_trim_studio`); `AllToolsInstrumentationTest` (Android 15) |
| Video | `video_convert` | Video Converter | Verified | `VideoToolsTest` + live `emulator-5554` Media3/MediaCodec execution (`AllToolsInstrumentationTest`) |
| Video | `video_metadata` | Video Metadata Viewer | Verified | `VideoToolsTest` + live `emulator-5554` `MediaMetadataRetriever` (`AllToolsInstrumentationTest`) |
| Video | `video_thumbnail` | Video Thumbnail Extractor | Verified | `VideoToolsTest` + live `emulator-5554` `MediaMetadataRetriever` (`AllToolsInstrumentationTest`) |
| Video | `video_to_gif` | Video to GIF | Verified | `GifCodecTest`, `VideoToolsTest`, `VideoToGifStudioPanel` (`video_to_gif_studio`) + `CaptionBoxRenderer`; visually verified on Android 15 |
| Video | `gif_frames` | GIF Frame Extractor | Verified | `GifCodecTest` & `VideoToolsTest` (multi-frame GIF89a extraction & corrupt/budget guards) |
| Video | `video_subtitle_extractor` | Video Subtitle Extractor | Verified | `VideoExtraTools`; `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Video | `video_frame_capture` | Video Frame Capture | Verified | `VideoExtraTools`; `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Video | `video_aspect_ratio` | Video Aspect Ratio Converter | Verified | `VideoExtraTools`; `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| GPS & Geo | `gps_geotag_live` | GPS Geotag Photo Studio (Live) | Verified | `GpsTools` + `GpsGeotagStudioPanel` Mode 1 (`gps_geotag_studio`, `GpsToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| GPS & Geo | `gps_geotag_custom` | Custom Location Geotagger | Verified | `GpsTools` + `GpsGeotagStudioPanel` Modes 2 & 3 (optional OSM Leaflet/Nominatim); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| GPS & Geo | `gps_coord_convert` | GPS Coordinate Converter | Verified | `GpsTools` + `GpsMathAndCities` (`GpsToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| GPS & Geo | `gps_distance` | GPS Distance Calculator | Verified | `GpsTools` + `GpsMathAndCities` (`GpsToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| GPS & Geo | `gps_location_qr` | Location QR Code Generator | Verified | `GpsTools` (`GpsToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| GPS & Geo | `gps_exif_viewer` | Photo EXIF & GPS Viewer | Verified | `GpsTools` (`GpsToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Utilities | `util_unit` | Unit Converter | Verified | `UtilityToolsTest` |
| Utilities | `util_temperature` | Temperature Converter | Verified | `UtilityToolsTest` |
| Utilities | `util_currency` | Currency Converter | Verified | `UtilityToolsTest` (offline/manual rate; live sync optional) |
| Utilities | `util_percent` | Percentage Calculator | Verified | `UtilityToolsTest` |
| Utilities | `util_age` | Age Calculator | Verified | `UtilityToolsTest` |
| Utilities | `util_date` | Date Calculator | Verified | `UtilityToolsTest` |
| Utilities | `util_stopwatch` | Stopwatch & Timer | Verified | `StopwatchTimerTool` & `StopwatchTimerPanel` (`UtilityToolsTest`, `ZeltonAppTest`) |
| Utilities | `util_qr_scan` | QR Scanner | Verified | Image QR decoding verified in `UtilityToolsTest` & `ZeltonAppTest`; live CameraX scanner requires physical camera |
| Utilities | `util_calculator` | Calculator | Verified | `CalculatorTool`, `MathExpressionEvaluatorTest` & `CalculatorPanel` (`UtilityToolsTest`, `ZeltonAppTest`) |
| Utilities | `util_rng` | Random Number Generator | Verified | `UtilityToolsTest` |
| Utilities | `util_world_clock` | World Clock | Verified | `UtilityExtraTools` (`UtilityExtraToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Utilities | `util_timezone_convert` | Time Zone Converter | Verified | `UtilityExtraTools` (`UtilityExtraToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Utilities | `util_loan_emi` | Loan EMI Calculator | Verified | `UtilityExtraTools` (`UtilityExtraToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Utilities | `util_simple_interest` | Simple Interest Calculator | Verified | `UtilityExtraTools` (`UtilityExtraToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Utilities | `util_compound_interest` | Compound Interest Calculator | Verified | `UtilityExtraTools` (`UtilityExtraToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Files | `files_zip` | ZIP Creator & Extractor | Verified | `FileToolsTest` |
| Files | `files_inspector` | File Inspector & Checksum | Verified | `FileToolsTest` |
| Files | `files_sha256_verify` | SHA-256 File Verifier | Verified | `FileExtraTools` (`FileExtraToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Files | `files_duplicate_finder` | File Duplicate Finder | Verified | `FileExtraTools` (`FileExtraToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Files | `files_type_detector` | File Type Detector | Verified | `FileExtraTools` (`FileExtraToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Files | `files_qr_reader` | QR Code Reader from Image | Verified | `FileExtraTools` (`FileExtraToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
| Files | `files_secure_token` | Secure Random Token Generator | Verified | `FileExtraTools` (`FileExtraToolsTest`); `TwoHundredToolRegistryTest` + `AllToolsInstrumentationTest` (Android 15) |
