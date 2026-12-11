/**
 * Bảng trên điện thoại: bảng ít cột (≤ 7) hiển thị dạng thẻ "nhãn: giá trị" thay vì bị cắt mép;
 * bảng nhiều cột (bảng điểm…) giữ cuộn ngang, cố định cột đầu. Chỉ gắn class/nhãn, không đổi nội dung.
 * Màn hình rộng: bỏ class nên bảng giữ nguyên như bản web.
 */
const MOBILE = "(max-width: 820px)";
const MAX_STACK_COLS = 7;

export function annotateTables(root: ParentNode = document) {
  const mobile = window.matchMedia(MOBILE).matches;
  root.querySelectorAll<HTMLTableElement>("table.table").forEach((t) => {
    if (!mobile) {
      t.classList.remove("stack", "scroll");
      return;
    }
    const heads = Array.from(t.querySelectorAll<HTMLTableCellElement>("thead th"));
    const stack = heads.length > 0 && heads.length <= MAX_STACK_COLS;
    t.classList.toggle("stack", stack);
    t.classList.toggle("scroll", !stack);
    if (!stack) return;
    const labels = heads.map((h) => (h.textContent ?? "").trim());
    t.querySelectorAll<HTMLTableRowElement>("tbody tr").forEach((tr) => {
      Array.from(tr.cells).forEach((td, i) => {
        if (td.colSpan > 1) return;
        const label = labels[i] ?? "";
        if (td.dataset.label !== label) td.dataset.label = label;
      });
    });
  });
}

export function startResponsiveTables() {
  let queued = false;
  const run = () => {
    queued = false;
    annotateTables();
  };
  const schedule = () => {
    if (queued) return;
    queued = true;
    requestAnimationFrame(run);
  };
  new MutationObserver(schedule).observe(document.body, { childList: true, subtree: true });
  window.matchMedia(MOBILE).addEventListener("change", schedule);
  schedule();
}
