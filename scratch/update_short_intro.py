import pptx
from pptx.util import Inches, Pt
from pptx.dml.color import RGBColor
from pptx.enum.text import PP_ALIGN

prs_path1 = r"C:\Users\nava6\LifeLink3\LifeLink_MAD_Review1_Presentation.pptx"
prs_path2 = r"C:\Users\nava6\.gemini\antigravity\brain\1875f17e-e505-4b4c-8460-8903ddf6d9c7\LifeLink_MAD_Review1_Presentation.pptx"

prs = pptx.Presentation(prs_path1)
slide3 = prs.slides[2]

COLOR_PRIMARY = RGBColor(15, 30, 60)
COLOR_BODY = RGBColor(45, 55, 72)

# Clear Slide 3 and set concise, high-impact text
if len(slide3.shapes) > 1 and slide3.shapes[1].has_text_frame:
    tf = slide3.shapes[1].text_frame
    tf.clear()
    tf.word_wrap = True
    
    # Short summary paragraph (2 sentences)
    p1 = tf.paragraphs[0]
    p1.space_after = Pt(14)
    p1.line_spacing = 1.25
    r1 = p1.add_run()
    r1.text = (
        "LifeLink is a native Android application that connects emergency patients with nearby compatible voluntary donors during the critical \"Golden Hour\". "
        "It solves the contact privacy flaw in existing apps by keeping phone numbers 100% confidential until a donation request is accepted."
    )
    r1.font.name = "Calibri"
    r1.font.size = Pt(16.5)
    r1.font.color.rgb = COLOR_BODY
    
    # 4 Key Takeaways bullets
    bullets = [
        ("Golden Hour Response", "Rapid discovery of nearby voluntary donors during trauma, surgeries, and critical shortages."),
        ("Zero Contact Leakage", "Phone numbers are stored in private sub-documents, completely hidden from public queries."),
        ("Biological Compatibility", "Matches donors by clinical compatibility (e.g., O- can donate to all 8 blood groups)."),
        ("Donor Safety Cooldown", "Automated gender-based recovery timers (90 days for males, 120 days for females).")
    ]
    
    for title, desc in bullets:
        p = tf.add_paragraph()
        p.space_after = Pt(8)
        p.level = 0
        
        rt = p.add_run()
        rt.text = "• " + title + ": "
        rt.font.name = "Calibri"
        rt.font.size = Pt(14.5)
        rt.font.bold = True
        rt.font.color.rgb = COLOR_PRIMARY
        
        rd = p.add_run()
        rd.text = desc
        rd.font.name = "Calibri"
        rd.font.size = Pt(14.5)
        rd.font.color.rgb = COLOR_BODY

prs.save(prs_path1)
prs.save(prs_path2)
print("Updated Slide 3 with short, neat PPT text successfully.")
