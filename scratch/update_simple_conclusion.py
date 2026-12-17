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

# Clear and set simple text on Slide 11
for shape in slide11.shapes:
    if shape.has_text_frame and shape != slide11.shapes[0] and shape.text.strip() != "1":
        tf = shape.text_frame
        tf.clear()
        tf.word_wrap = True
        
        # Simple Summary Paragraph
        p1 = tf.paragraphs[0]
        p1.space_after = Pt(16)
        p1.line_spacing = 1.25
        r1 = p1.add_run()
        r1.text = (
            "LifeLink makes voluntary blood donation fast, safe, and private. "
            "In Phase-1, we successfully built the core app that protects donor phone numbers from public spam, "
            "matches compatible blood groups, and tracks medical recovery cooldowns automatically."
        )
        r1.font.name = "Calibri"
        r1.font.size = Pt(17)
        r1.font.color.rgb = COLOR_BODY
        
        # Sub-heading
        p2 = tf.add_paragraph()
        p2.space_after = Pt(10)
        r2 = p2.add_run()
        r2.text = "Key Takeaways:"
        r2.font.name = "Calibri"
        r2.font.size = Pt(17)
        r2.font.bold = True
        r2.font.color.rgb = COLOR_PRIMARY
        
        # Simple bullets
        bullets = [
            ("Privacy Guaranteed", "Phone numbers are 100% hidden until a donor accepts a request."),
            ("Smart Matching", "Matches donors based on biological compatibility, not just exact match."),
            ("Donor Health Safety", "Automated cooldown timer (90 days male, 120 days female) prevents early donations."),
            ("Next Step (Phase-2)", "Add interactive donor search UI and one-tap calling for accepted donors.")
        ]
        
        for prefix, desc in bullets:
            bp = tf.add_paragraph()
            bp.space_after = Pt(8)
            bp.level = 0
            
            br1 = bp.add_run()
            br1.text = "• " + prefix + ": "
            br1.font.name = "Calibri"
            br1.font.size = Pt(15)
            br1.font.bold = True
            br1.font.color.rgb = COLOR_PRIMARY
            
            br2 = bp.add_run()
            br2.text = desc
            br2.font.name = "Calibri"
            br2.font.size = Pt(15)
            br2.font.color.rgb = COLOR_BODY

prs.save(prs_path1)
prs.save(prs_path2)
print("Updated Slide 11 with simple conclusion.")
