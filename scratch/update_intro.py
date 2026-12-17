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
COLOR_TITLE = RGBColor(180, 25, 25)

# Shape 0 is title
# Shape 1 is content
if len(slide3.shapes) > 1 and slide3.shapes[1].has_text_frame:
    tf = slide3.shapes[1].text_frame
    tf.clear()
    tf.word_wrap = True
    
    # Paragraph 1: Overview & Critical Need
    p1 = tf.paragraphs[0]
    p1.space_after = Pt(14)
    p1.line_spacing = 1.2
    r1 = p1.add_run()
    r1.text = (
        "LifeLink is a native Android mobile application designed to rapidly connect emergency patients with "
        "nearby eligible voluntary blood donors in real time. In life-critical situations such as vehicular trauma, "
        "major surgeries, and thalassemia transfusions, timely access to compatible blood during the \"Golden Hour\" "
        "is the deciding factor between life and death. Traditional centralized blood bank systems often face localized "
        "shortages, delayed communication, and static records, creating an urgent need for an agile, mobile-first donor network."
    )
    r1.font.name = "Calibri"
    r1.font.size = Pt(16)
    r1.font.color.rgb = COLOR_BODY
    
    # Paragraph 2: Privacy Innovation & Clinical Safety
    p2 = tf.add_paragraph()
    p2.space_after = Pt(10)
    p2.line_spacing = 1.2
    r2 = p2.add_run()
    r2.text = (
        "While existing donor applications attempt to bridge this gap, they suffer from severe privacy vulnerabilities "
        "by publicly broadcasting personal phone numbers on the internet, leading to harassment, spam, and donor attrition. "
        "LifeLink solves this through a zero-leakage, sub-document privacy architecture where contact numbers remain strictly "
        "hidden until an eligible donor accepts a request. Coupled with automated biological blood group compatibility and "
        "gender-based cooldown tracking, LifeLink ensures a safe, clinically compliant, and sustainable voluntary donation ecosystem."
    )
    r2.font.name = "Calibri"
    r2.font.size = Pt(16)
    r2.font.color.rgb = COLOR_BODY

prs.save(prs_path1)
prs.save(prs_path2)
print("Updated Slide 3 with paragraph introduction successfully.")
