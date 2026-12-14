# -*- coding: utf-8 -*-
import openpyxl
from openpyxl.styles import Font, Alignment, PatternFill, Border, Side
import re

def parse_md_table(md_path):
    with open(md_path, 'r', encoding='utf-8') as f:
        lines = f.readlines()
    
    table_lines = []
    in_table = False
    for line in lines:
        line = line.strip()
        if line.startswith('|') and '|------|' in line:
            in_table = True
            continue
        if in_table and line.startswith('|'):
            parts = [p.strip() for p in line.split('|')[1:-1]]
            if len(parts) == 7:
                table_lines.append(parts)
    
    return table_lines

def main():
    md_path = '功能清单.md'
    table_data = parse_md_table(md_path)
    
    if not table_data:
        print("未找到表格数据")
        return
    
    wb = openpyxl.Workbook()
    ws = wb.active
    ws.title = "功能清单"
    
    header_font = Font(bold=True, size=12, color="FFFFFF")
    header_fill = PatternFill(start_color="4472C4", end_color="4472C4", fill_type="solid")
    data_font = Font(size=11)
    alignment = Alignment(wrap_text=True, vertical="center", horizontal="left")
    
    thin_border = Border(
        left=Side(style='thin'),
        right=Side(style='thin'),
        top=Side(style='thin'),
        bottom=Side(style='thin')
    )
    
    headers = table_data[0]
    for col_idx, header in enumerate(headers, 1):
        cell = ws.cell(row=1, column=col_idx, value=header)
        cell.font = header_font
        cell.fill = header_fill
        cell.alignment = Alignment(wrap_text=True, vertical="center", horizontal="center")
        cell.border = thin_border
    
    for row_idx, row in enumerate(table_data[1:], 2):
        for col_idx, cell_value in enumerate(row, 1):
            cell_value = cell_value.replace('<br>', '\n')
            cell = ws.cell(row=row_idx, column=col_idx, value=cell_value)
            cell.font = data_font
            cell.alignment = alignment
            cell.border = thin_border
    
    ws.column_dimensions['A'].width = 8
    ws.column_dimensions['B'].width = 28
    ws.column_dimensions['C'].width = 14
    ws.column_dimensions['D'].width = 20
    ws.column_dimensions['E'].width = 20
    ws.column_dimensions['F'].width = 80
    ws.column_dimensions['G'].width = 10
    
    for row in range(1, len(table_data) + 1):
        ws.row_dimensions[row].height = 40
    
    output_file = '功能清单.xlsx'
    wb.save(output_file)
    print(f"Excel文件已生成: {output_file}, 共{len(table_data)-1}条功能数据")

if __name__ == "__main__":
    main()
