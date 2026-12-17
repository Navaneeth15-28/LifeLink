import pptx
from pptx.util import Inches, Pt
from pptx.dml.color import RGBColor
from pptx.enum.text import PP_ALIGN

prs_path1 = r"C:\Users\nava6\LifeLink3\LifeLink_MAD_Review1_Presentation.pptx"
prs_path2 = r"C:\Users\nava6\.gemini\antigravity\brain\1875f17e-e505-4b4c-8460-8903ddf6d9c7\LifeLink_MAD_Review1_Presentation.pptx"

prs = pptx.Presentation(prs_path1)
slide11 = prs.slides[10]

COLOR_PRIMARY = RGBColor(15, 30, 60)
COLOR_BODY = RGBColor(45, 55, 72)

# Clear existing text shapes other than title and page number
for shape in slide11.shapes:
    if shape.has_text_frame and shape != slide11.shapes[0] and shape.text.strip() != "1":
        tf = shape.text_frame
        tf.clear()
        tf.word_wrap = True
        
        # Paragraph 1: Conclusion Statement
        p1 = tf.paragraphs[0]
        p1.space_after = Pt(14)
        p1.line_spacing = 1.2
        r1 = p1.add_run()
        r1.text = (
            "In conclusion, LifeLink successfully addresses the critical privacy, safety, and clinical limitations "
            "inherent in traditional blood donor applications. By decoupling personal contact details from public profiles "
            "into isolated Firestore sub-documents, LifeLink delivers a zero-leakage guarantee that protects voluntary donors "
            "from spam and harassment. Coupled with automated biological compatibility matching, physiological gender-based "
            "cooldowns, and atomic registration batches, Phase-1 establishes a robust, secure, and production-ready mobile health foundation."
        )
        r1.font.name = "Calibri"
        r1.font.size = Pt(15)
        r1.font.color.rgb = COLOR_BODY
        
        # Heading for Future Scope
        p2 = tf.add_paragraph()
        p2.space_after = Pt(8)
        r2 = p2.add_run()
        r2.text = "Phase-2 Deliverables (Upcoming Scope):"
        r2.font.name = "Calibri"
        r2.font.size = Pt(15)
        r2.font.bold = True
        r2.font.color.rgb = COLOR_PRIMARY
        
        # Bullets for upcoming deliverables
        bullets = [
            ("Interactive Donor Search UI", "Card-based discovery with real-time compatibility filter chips."),
            ("Transactional Accept & Direct Dial", "One-click request acceptance revealing phone with direct ACTION_DIAL intent."),
            ("Donation Lifecycle & History", "Automated donation logging that updates total donor counts and initiates cooldowns."),
            ("Production Security Rules", "Enforcement of document-level Firestore security rules on the live cloud.")
        ]
        
        for prefix, desc in bullets:
            bp = tf.add_paragraph()
            bp.space_after = Pt(6)
            bp.level = 0
            
            br1 = bp.add_run()
            br1.text = "• " + prefix + ": "
            br1.font.name = "Calibri"
            br1.font.size = Pt(13)
            br1.font.bold = True
            br1.font.color.rgb = COLOR_PRIMARY
            
            br2 = bp.add_run()
            br2.text = desc
            br2.font.name = "Calibri"
            br2.font.size = Pt(13)
            br2.font.color.rgb = COLOR_BODY

prs.save(prs_path1)
prs.save(prs_path2)
print("Updated Slide 11 Conclusion successfully.")
