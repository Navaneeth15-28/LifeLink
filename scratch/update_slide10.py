import pptx
from pptx.util import Inches, Pt
from pptx.dml.color import RGBColor
from pptx.enum.text import PP_ALIGN

prs_path1 = r"C:\Users\nava6\LifeLink3\LifeLink_MAD_Review1_Presentation.pptx"
prs_path2 = r"C:\Users\nava6\.gemini\antigravity\brain\1875f17e-e505-4b4c-8460-8903ddf6d9c7\LifeLink_MAD_Review1_Presentation.pptx"
chart_path = r"C:\Users\nava6\LifeLink3\compatibility_graph.png"

prs = pptx.Presentation(prs_path1)
slide10 = prs.slides[9]

COLOR_PRIMARY = RGBColor(15, 30, 60)
COLOR_BODY = RGBColor(45, 55, 72)
COLOR_ACCENT = RGBColor(40, 120, 80)

# Remove old shapes except title and page num
shapes_to_remove = []
for idx, shape in enumerate(slide10.shapes):
    if idx != 0 and shape.name != "Google Shape;206;p24":
        if not (shape.has_text_frame and shape.text.strip() == "1"):
            shapes_to_remove.append(shape)

for s in shapes_to_remove:
    sp = s._element
    sp.getparent().remove(sp)

# 1. Add Verification Table on the Left
left_table = Inches(0.5)
top_table = Inches(1.8)
width_table = Inches(4.5)
height_table = Inches(4.8)

table_shape = slide10.shapes.add_table(6, 3, left_table, top_table, width_table, height_table)
table = table_shape.table
table.columns[0].width = Inches(1.8)
table.columns[1].width = Inches(1.1)
table.columns[2].width = Inches(1.6)

headers = ["Module / Feature", "Status", "Outcome"]
for c_idx, h in enumerate(headers):
    cell = table.cell(0, c_idx)
    cell.fill.solid()
    cell.fill.fore_color.rgb = COLOR_PRIMARY
    cell.text = h
    p = cell.text_frame.paragraphs[0]
    p.alignment = PP_ALIGN.CENTER
    r = p.runs[0]
    r.font.name = "Calibri"
    r.font.size = Pt(11)
    r.font.bold = True
    r.font.color.rgb = RGBColor(255, 255, 255)

data = [
    ("Gradle Build", "Done", "BUILD SUCCESSFUL"),
    ("Compatibility Tests", "Done", "100% Pass (A+, O-, AB+)"),
    ("Cooldown Tests", "Done", "100% Pass (Male/Female)"),
    ("Phone Privacy", "Verified", "100% Hidden in users/"),
    ("Health Screening", "Verified", "Blocks unsafe inputs")
]

for r_idx, row in enumerate(data, start=1):
    for c_idx, val in enumerate(row):
        cell = table.cell(r_idx, c_idx)
        cell.fill.solid()
        cell.fill.fore_color.rgb = RGBColor(245, 248, 252) if r_idx % 2 == 1 else RGBColor(255, 255, 255)
        cell.text = val
        p = cell.text_frame.paragraphs[0]
        r = p.runs[0]
        r.font.name = "Calibri"
        r.font.size = Pt(9.5)
        if c_idx == 1:
            p.alignment = PP_ALIGN.CENTER
            r.font.bold = True
            r.font.color.rgb = COLOR_ACCENT
        elif c_idx == 0:
            r.font.bold = True
            r.font.color.rgb = COLOR_BODY
        else:
            r.font.color.rgb = COLOR_BODY

# 2. Add Chart on the Right
left_chart = Inches(5.2)
top_chart = Inches(1.8)
width_chart = Inches(4.3)
height_chart = Inches(4.8)

slide10.shapes.add_picture(chart_path, left_chart, top_chart, width_chart, height_chart)

prs.save(prs_path1)
prs.save(prs_path2)
print("Updated Slide 10 with both Table and Graph successfully.")
