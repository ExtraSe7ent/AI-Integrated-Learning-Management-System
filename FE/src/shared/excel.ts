import ExcelJS from "exceljs";

/** Reads the first sheet of an .xlsx file; the first row holds the headers. Row numbers match Excel (data from 2). */
export async function readSheet(file: File): Promise<{ row: number; values: Record<string, string> }[]> {
  const workbook = new ExcelJS.Workbook();
  await workbook.xlsx.load(await file.arrayBuffer());
  const sheet = workbook.worksheets[0];
  if (!sheet) return [];
  const headers: string[] = [];
  sheet.getRow(1).eachCell({ includeEmpty: true }, (cell, col) => {
    headers[col] = normalize(String(cell.text ?? ""));
  });
  const rows: { row: number; values: Record<string, string> }[] = [];
  sheet.eachRow((row, number) => {
    if (number === 1) return;
    const values: Record<string, string> = {};
    row.eachCell({ includeEmpty: true }, (cell, col) => {
      if (headers[col]) values[headers[col]] = String(cell.text ?? "").trim();
    });
    if (Object.values(values).some((v) => v)) rows.push({ row: number, values });
  });
  return rows;
}

/** Header names without accents or spaces, so "Mã sinh viên", "MSSV" and "ma" all match. */
export function normalize(header: string): string {
  return header
    .normalize("NFD")
    .replace(/\p{M}/gu, "")
    .replace(/đ/gi, "d")
    .toLowerCase()
    .replace(/[^a-z0-9]/g, "");
}

export function pick(values: Record<string, string>, ...keys: string[]): string {
  for (const key of keys) {
    const found = values[normalize(key)];
    if (found) return found;
  }
  return "";
}

export async function download(fileName: string, sheetName: string, header: string[], rows: (string | number | null | undefined)[][]) {
  const workbook = new ExcelJS.Workbook();
  const sheet = workbook.addWorksheet(sheetName);
  sheet.addRow(header).font = { bold: true };
  rows.forEach((r) => sheet.addRow(r.map((v) => (v === null || v === undefined ? "" : v))));
  sheet.columns.forEach((column) => {
    column.width = Math.max(12, ...((column.values ?? []) as unknown[]).map((v) => String(v ?? "").length + 2));
  });
  const buffer = await workbook.xlsx.writeBuffer();
  const url = URL.createObjectURL(new Blob([buffer], { type: "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" }));
  const a = document.createElement("a");
  a.href = url;
  a.download = fileName;
  a.click();
  setTimeout(() => URL.revokeObjectURL(url), 10_000);
}
