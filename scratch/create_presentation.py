import os
import pptx
from pptx.util import Inches, Pt
from pptx.dml.color import RGBColor
from pptx.enum.text import PP_ALIGN
from pptx.enum.shapes import MSO_SHAPE

template_path = r"C:\Users\nava6\.gemini\antigravity\brain\1875f17e-e505-4b4c-8460-8903ddf6d9c7\.user_uploaded\media_1795526307307_e1411933.pptx"
output_path1 = r"C:\Users\nava6\LifeLink3\LifeLink_MAD_Review1_Presentation.pptx"
output_path2 = r"C:\Users\nava6\.gemini\antigravity\brain\1875f17e-e505-4b4c-8460-8903ddf6d9c7\LifeLink_MAD_Review1_Presentation.pptx"

prs = pptx.Presentation(template_path)

# Color Palette
COLOR_TITLE = RGBColor(180, 25, 25)      # Blood Crimson / Deep Red
COLOR_PRIMARY = RGBColor(15, 30, 60)     # Deep Navy
COLOR_BODY = RGBColor(45, 55, 72)        # Dark Charcoal
COLOR_ACCENT = RGBColor(40, 120, 80)     # Emerald Green
COLOR_MUTED = RGBColor(100, 110, 125)    # Slate Gray
COLOR_CARD_BG = RGBColor(248, 250, 252)  # Light Off-White/Ice
COLOR_CARD_BORDER = RGBColor(220, 225, 230)

def set_font(run, font_name="Calibri", size_pt=18, bold=False, color=COLOR_BODY):
    run.font.name = font_name
    run.font.size = Pt(size_pt)
    run.font.bold = bold
    run.font.color.rgb = color

def clear_and_set_title(slide, title_text):
    for shape in slide.shapes:
        if shape.has_text_frame and (shape == slide.shapes[0] or "Title" in shape.name or shape.text.strip() == title_text):
            tf = shape.text_frame
            tf.clear()
            p = tf.paragraphs[0]
            p.text = title_text
            p.alignment = PP_ALIGN.LEFT
            set_font(p.runs[0], "Calibri", 28, bold=True, color=COLOR_PRIMARY)
            return shape
    return None

def set_content_bullets(text_frame, bullet_items, font_size=18, space_after=10):
    text_frame.clear()
    for idx, item in enumerate(bullet_items):
        if idx == 0:
            p = text_frame.paragraphs[0]
        else:
            p = text_frame.add_paragraph()
        
        p.space_after = Pt(space_after)
        p.level = 0
        
        if isinstance(item, tuple):
            # Bold prefix + normal text
            bold_prefix, normal_text = item
            r1 = p.add_run()
            r1.text = "• " + bold_prefix + ": "
            set_font(r1, "Calibri", font_size, bold=True, color=COLOR_PRIMARY)
            
            r2 = p.add_run()
            r2.text = normal_text
            set_font(r2, "Calibri", font_size, bold=False, color=COLOR_BODY)
        else:
            r = p.add_run()
            r.text = "• " + item
            set_font(r, "Calibri", font_size, bold=False, color=COLOR_BODY)

# ==============================================================================
# SLIDE 1: Title Slide
# ==============================================================================
slide1 = prs.slides[0]
for shape in slide1.shapes:
    if shape.has_text_frame:
        txt = shape.text
        if "Project Title" in txt:
            tf = shape.text_frame
            tf.clear()
            p = tf.paragraphs[0]
            p.text = "LifeLink: Blood Donor Finder App"
            set_font(p.runs[0], "Calibri", 32, bold=True, color=COLOR_TITLE)
            p2 = tf.add_paragraph()
            p2.text = "Privacy-Preserving Emergency Blood Donation System"
            set_font(p2.runs[0], "Calibri", 18, bold=False, color=COLOR_MUTED)
        elif "Under the Guidance of" in txt:
            tf = shape.text_frame
            tf.clear()
            p1 = tf.paragraphs[0]
            p1.text = "Under the Guidance of:"
            set_font(p1.runs[0], "Calibri", 14, bold=True, color=COLOR_PRIMARY)
            p2 = tf.add_paragraph()
            p2.text = "[Guide Name]\nAssistant Professor\nDept. of CSE (Data Science)"
            set_font(p2.runs[0], "Calibri", 13, bold=False, color=COLOR_BODY)
        elif "Project Team" in txt:
            tf = shape.text_frame
            tf.clear()
            p1 = tf.paragraphs[0]
            p1.text = "Project Team Members:"
            set_font(p1.runs[0], "Calibri", 14, bold=True, color=COLOR_PRIMARY)
            p2 = tf.add_paragraph()
            p2.text = "1. [Student Name 1]  (1BM2XDSXXX)\n2. [Student Name 2]  (1BM2XDSXXX)\n3. [Student Name 3]  (1BM2XDSXXX)"
            set_font(p2.runs[0], "Calibri", 13, bold=False, color=COLOR_BODY)

# ==============================================================================
# SLIDE 2: Agenda
# ==============================================================================
slide2 = prs.slides[1]
clear_and_set_title(slide2, "Agenda")
agenda_items = [
    ("Introduction & Significance", "Need for privacy-first emergency blood donation"),
    ("Problem Statement & Objectives", "Contact leakage risks and algorithmic goals"),
    ("Literature Review & Gap", "Limitations of current apps and social groups"),
    ("Proposed System Architecture", "Isolated sub-document data security model"),
    ("Technology Stack", "100% Kotlin, Android Jetpack, Firebase Spark Plan"),
    ("System Design", "Layered MVVM architecture and data flow"),
    ("Implementation (Phase 1)", "Utilities, privacy models, and screening flow"),
    ("Results & Live Demonstration", "Test execution and Firestore zero-leakage check"),
    ("Conclusion & Future Scope", "Review summary and Phase 2 roadmap")
]
if len(slide2.shapes) > 1 and slide2.shapes[1].has_text_frame:
    set_content_bullets(slide2.shapes[1].text_frame, agenda_items, font_size=15, space_after=6)

# ==============================================================================
# SLIDE 3: Introduction
# ==============================================================================
slide3 = prs.slides[2]
clear_and_set_title(slide3, "Introduction & Significance")
intro_items = [
    ("Emergency Response Need", "Critical medical emergencies require rapid blood donor discovery within the golden hour."),
    ("The Privacy Problem", "Existing apps expose donor phone numbers publicly, resulting in unsolicited calls, spam, and donor dropout."),
    ("LifeLink Solution", "A native Android application that connects patients and donors with complete zero-leakage phone protection."),
    ("Biological Compatibility", "Replaces simplistic exact-match searches with clinical cross-group compatibility rules."),
    ("Automated Safety", "Enforces gender-based physiological cooldown periods to safeguard voluntary donor health.")
]
if len(slide3.shapes) > 1 and slide3.shapes[1].has_text_frame:
    set_content_bullets(slide3.shapes[1].text_frame, intro_items, font_size=17, space_after=12)

# ==============================================================================
# SLIDE 4: Problem Statement & Objectives
# ==============================================================================
slide4 = prs.slides[3]
clear_and_set_title(slide4, "Problem Statement & Objectives")
prob_items = [
    ("Problem Statement", "Current voluntary donation platforms publicly broadcast personal phone numbers, fail to verify biological compatibility, and lack automated medical cooldown tracking."),
    ("Objective 1 (Privacy)", "Isolate contact numbers into encrypted private sub-documents, revealed only upon mutual request acceptance."),
    ("Objective 2 (Compatibility)", "Implement bidirectional blood compatibility matching (e.g., O- can donate to all, AB+ can receive from all)."),
    ("Objective 3 (Donor Safety)", "Automate clinical cooldown tracking (Male: 90 days, Female: 120 days) and mandatory health pre-screening."),
    ("Objective 4 (ACID Transactions)", "Prevent race conditions so only one donor can accept a pending request at any given time.")
]
if len(slide4.shapes) > 1 and slide4.shapes[1].has_text_frame:
    set_content_bullets(slide4.shapes[1].text_frame, prob_items, font_size=16, space_after=10)

# ==============================================================================
# SLIDE 5: Literature Review
# ==============================================================================
slide5 = prs.slides[4]
clear_and_set_title(slide5, "Literature Review & Research Gap")
lit_items = [
    ("Centralized Blood Banks", "Provide static inventories with delayed updates; lack real-time decentralized emergency donor dispatch."),
    ("Social Media Groups", "High noise-to-signal ratio, outdated requests, spam, and unverified contact numbers."),
    ("Existing Commercial Apps", "Store phone numbers directly in public database documents (`sharePhonePublicly = true`), causing severe privacy leaks."),
    ("Clinical Omissions", "Existing systems rely only on identical blood group queries, ignoring valid cross-type compatibility."),
    ("Identified Research Gap", "Absence of a secure mobile architecture that combines sub-document privacy, clinical compatibility, and transactional acceptance on a free cloud tier.")
]
if len(slide5.shapes) > 1 and slide5.shapes[1].has_text_frame:
    set_content_bullets(slide5.shapes[1].text_frame, lit_items, font_size=16, space_after=10)

# ==============================================================================
# SLIDE 6: Proposed System
# ==============================================================================
slide6 = prs.slides[5]
clear_and_set_title(slide6, "Proposed System & Key Innovations")
prop_items = [
    ("Sub-Document Privacy Enclave", "Public `users/{uid}` contains donor credentials with phone excluded (@get:Exclude). Contact lives in `users/{uid}/private/contact`."),
    ("Conditional Two-Way Reveal", "Phone numbers are released only when a donor formally accepts an emergency request."),
    ("Multi-Directional Matching", "Automates donor-to-recipient and recipient-to-donor compatibility for maximum emergency responsiveness."),
    ("Standardized Geographical Filtering", "Predefined city dropdowns (Bengaluru, Mysuru, etc.) eliminate search failures caused by spelling discrepancies."),
    ("Mandatory Pre-Screening", "Requires confirmed 3-point donor health clearance (Age 18-65, Weight >= 45 kg, Health status) during registration.")
]
if len(slide6.shapes) > 1 and slide6.shapes[1].has_text_frame:
    set_content_bullets(slide6.shapes[1].text_frame, prop_items, font_size=16, space_after=10)

# ==============================================================================
# SLIDE 7: Technology Stack
# ==============================================================================
slide7 = prs.slides[6]
clear_and_set_title(slide7, "Technology Stack")
tech_items = [
    ("Programming Language", "100% Kotlin (Modern, expressive, and type-safe Android development)."),
    ("Architectural Pattern", "MVVM (Model - View - ViewModel) with Android Architecture Components."),
    ("UI & Presentation", "Material Design 3 (Crimson Blood Palette), ViewBinding, Navigation Component."),
    ("Asynchronous Concurrency", "Kotlin Coroutines (`suspend`) and LiveData for non-blocking UI operations."),
    ("Cloud Backend", "Google Firebase Authentication (Email/Password & Password Reset)."),
    ("Cloud Database", "Google Cloud Firestore (Document NoSQL with Atomic Batches & Transactions)."),
    ("Cost Optimization", "100% compliant with Firebase Free Spark Plan (No paid APIs or third-party servers).")
]
if len(slide7.shapes) > 1 and slide7.shapes[1].has_text_frame:
    set_content_bullets(slide7.shapes[1].text_frame, tech_items, font_size=16, space_after=8)

# ==============================================================================
# SLIDE 8: System Design & Architecture
# ==============================================================================
slide8 = prs.slides[7]
clear_and_set_title(slide8, "System Design & Architecture")
# For slide 8, clear the text placeholder and build an architectural card diagram
if len(slide8.shapes) > 1 and slide8.shapes[1].has_text_frame:
    slide8.shapes[1].text_frame.clear()
    slide8.shapes[1].text = ""

# Add 3 architectural layered cards
left = Inches(0.8)
top = Inches(2.0)
width = Inches(2.6)
height = Inches(4.5)

layers = [
    ("UI Layer (Android)", [
        "Login & Register Fragments",
        "Home Dashboard Fragment",
        "Requests & Donor List",
        "Profile & Settings",
        "Material 3 ViewBinding"
    ], RGBColor(220, 235, 252)),
    ("ViewModel & Repository", [
        "AuthViewModel (Coroutines)",
        "RequestsViewModel (State)",
        "FirebaseRepository (Single Truth)",
        "BloodCompatibility Matrix",
        "CooldownUtils Engine"
    ], RGBColor(254, 235, 235)),
    ("Cloud Backend (Firestore)", [
        "Firebase Auth (User Accounts)",
        "users/{uid} (Public Profile)",
        "users/.../contact (Private Phone)",
        "requests/{id} (Pending/Active)",
        "Atomic Batches & Transactions"
    ], RGBColor(235, 248, 235))
]

for i, (title, points, bg_color) in enumerate(layers):
    cur_left = left + Inches(i * 2.9)
    # Background card
    card = slide8.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, cur_left, top, width, height)
    card.fill.solid()
    card.fill.fore_color.rgb = bg_color
    card.line.color.rgb = COLOR_CARD_BORDER
    card.line.width = Pt(1.5)
    
    tf = card.text_frame
    tf.word_wrap = True
    tf.margin_left = Inches(0.15)
    tf.margin_right = Inches(0.15)
    tf.margin_top = Inches(0.2)
    
    p = tf.paragraphs[0]
    p.text = title
    p.alignment = PP_ALIGN.CENTER
    set_font(p.runs[0], "Calibri", 15, bold=True, color=COLOR_PRIMARY)
    p.space_after = Pt(12)
    
    for pt in points:
        bp = tf.add_paragraph()
        bp.text = "• " + pt
        bp.space_after = Pt(8)
        set_font(bp.runs[0], "Calibri", 12, bold=False, color=COLOR_BODY)

# ==============================================================================
# SLIDE 9: Implementation (Phase-1 Modules)
# ==============================================================================
slide9 = prs.slides[8]
clear_and_set_title(slide9, "Implementation: Phase-1 Modules")
imp_items = [
    ("Module 1 (Clinical Utilities)", "Implemented `BloodCompatibility` matrix for clinical matching and `CooldownUtils` for gender-based donation recovery."),
    ("Module 2 (Zero-Leakage Privacy)", "Annotated `phone` with `@get:Exclude` in `User` and `BloodRequest` models, ensuring zero contact exposure in public collections."),
    ("Module 3 (Atomic Registration)", "Auth account creation combined with atomic Firestore write batch for public profile and private contact sub-document."),
    ("Module 4 (Donor Screening)", "Built full client-side registration screening with age verification (18-65) and 3 mandatory medical clearance checks."),
    ("Module 5 (Account Recovery)", "Integrated self-service 'Forgot Password?' email reset flow in `LoginFragment`.")
]
if len(slide9.shapes) > 1 and slide9.shapes[1].has_text_frame:
    set_content_bullets(slide9.shapes[1].text_frame, imp_items, font_size=16, space_after=10)

# ==============================================================================
# SLIDE 10: Results & Verification
# ==============================================================================
slide10 = prs.slides[9]
clear_and_set_title(slide10, "Results & Verification")
if len(slide10.shapes) > 1 and slide10.shapes[1].has_text_frame:
    slide10.shapes[1].text_frame.clear()
    slide10.shapes[1].text = ""

# Create a clean results table on slide 10
table_shape = slide10.shapes.add_table(6, 3, Inches(0.8), Inches(2.0), Inches(8.4), Inches(4.5))
table = table_shape.table
table.columns[0].width = Inches(3.2)
table.columns[1].width = Inches(2.2)
table.columns[2].width = Inches(3.0)

headers = ["Module / Feature", "Phase-1 Status", "Verification Outcome"]
for c_idx, h in enumerate(headers):
    cell = table.cell(0, c_idx)
    cell.fill.solid()
    cell.fill.fore_color.rgb = COLOR_PRIMARY
    cell.text = h
    p = cell.text_frame.paragraphs[0]
    p.alignment = PP_ALIGN.CENTER
    set_font(p.runs[0], "Calibri", 13, bold=True, color=RGBColor(255, 255, 255))

data = [
    ("Kotlin Gradle Build", "Completed", "BUILD SUCCESSFUL (0 errors)"),
    ("Blood Compatibility Unit Tests", "Completed", "100% Pass (A+, O-, AB+ matrix verified)"),
    ("Gender Cooldown Boundary Tests", "Completed", "100% Pass (Male 90d, Female 120d)"),
    ("Contact Privacy Enclave", "Verified", "Phone 100% hidden in users/{uid}"),
    ("Eligibility & Screening Checks", "Active in App", "Blocks registration if criteria unmet")
]

for r_idx, row in enumerate(data, start=1):
    for c_idx, val in enumerate(row):
        cell = table.cell(r_idx, c_idx)
        cell.fill.solid()
        cell.fill.fore_color.rgb = RGBColor(245, 248, 252) if r_idx % 2 == 1 else RGBColor(255, 255, 255)
        cell.text = val
        p = cell.text_frame.paragraphs[0]
        if c_idx == 1:
            p.alignment = PP_ALIGN.CENTER
            set_font(p.runs[0], "Calibri", 12, bold=True, color=COLOR_ACCENT)
        else:
            set_font(p.runs[0], "Calibri", 12, bold=(c_idx==0), color=COLOR_BODY)

# ==============================================================================
# SLIDE 11: Conclusion
# ==============================================================================
slide11 = prs.slides[10]
clear_and_set_title(slide11, "Conclusion & Phase-2 Roadmap")
# Slide 11 in template had no content box, add one
tx_box = slide11.shapes.add_textbox(Inches(0.8), Inches(2.0), Inches(8.4), Inches(4.5))
tf11 = tx_box.text_frame
tf11.word_wrap = True

conc_items = [
    ("Phase-1 Summary", "Successfully established a privacy-preserving, production-grade Android foundation with zero contact leakage, clinical compatibility, and strict donor verification."),
    ("Phase-2 Roadmap (Upcoming)", "Complete user-facing features for subsequent reviews:"),
    ("1. Live Donor Search UI", "Interactive compatibility filter chips and city-based donor discovery cards."),
    ("2. Concurrency-Safe Accept Flow", "In-app request acceptance with phone reveal and direct ACTION_DIAL phone intent."),
    ("3. Donation Lifecycle Tracking", "Post-donation record creation updating total donations and restarting the cooldown timer."),
    ("4. Security Rules Deployment", "Firestore document-level access rules enforcing privacy in production.")
]
set_content_bullets(tf11, conc_items, font_size=16, space_after=10)

# ==============================================================================
# SLIDE 12: References
# ==============================================================================
slide12 = prs.slides[11]
clear_and_set_title(slide12, "References")
ref_items = [
    ("World Health Organization (WHO)", "'Blood Donor Selection: Guidelines on Assessing Donor Suitability for Blood Donation', WHO Guidelines, Geneva, 2012."),
    ("Google Developers", "'Guide to App Architecture', Android Jetpack Documentation, Google, 2024. [Online: developer.android.com/topic/architecture]"),
    ("Google Cloud", "'Structure Data in Cloud Firestore: Subcollections and Hierarchical Data', Firebase Documentation, 2024."),
    ("National Blood Transfusion Council (NBTC)", "'Standards for Blood Banks & Blood Transfusion Services', Ministry of Health and Family Welfare, Govt. of India."),
    ("IEEE Standards", "E. Gamma et al., 'Design Patterns: Elements of Reusable Object-Oriented Software', Addison-Wesley Professional.")
]
if len(slide12.shapes) > 1 and slide12.shapes[1].has_text_frame:
    set_content_bullets(slide12.shapes[1].text_frame, ref_items, font_size=14, space_after=12)

# Save presentation
prs.save(output_path1)
prs.save(output_path2)
print("SUCCESS: Presentation generated at:")
print(f"  1. {output_path1}")
print(f"  2. {output_path2}")
