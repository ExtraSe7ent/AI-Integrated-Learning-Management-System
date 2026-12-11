import { isNative, registerBackHandler } from "./native";

/**
 * Android WebView mở ô chọn (<select>) thành hộp thoại nổi giữa màn hình. Hàm này chặn việc đó và vẽ danh sách xổ
 * xuống ngay dưới ô (hoặc phía trên nếu hết chỗ), cuộn được, khớp với giao diện web. Chỉ chạy trong app Android.
 */
export function startSelectDropdown() {
  if (!isNative()) return;
  let pop: HTMLDivElement | undefined;
  let owner: HTMLSelectElement | undefined;
  let unregister: (() => void) | undefined;

  const close = () => {
    pop?.remove();
    owner?.classList.remove("sel-open");
    unregister?.();
    pop = owner = unregister = undefined;
  };

  const open = (select: HTMLSelectElement) => {
    close();
    owner = select;
    select.classList.add("sel-open");
    const rect = select.getBoundingClientRect();
    const box = document.createElement("div");
    box.className = "sel-pop";
    box.setAttribute("role", "listbox");
    for (const opt of Array.from(select.options)) {
      const item = document.createElement("button");
      item.type = "button";
      item.className = "sel-item" + (opt.selected ? " on" : "");
      item.setAttribute("role", "option");
      item.setAttribute("aria-selected", String(opt.selected));
      item.disabled = opt.disabled;
      const label = document.createElement("span");
      label.textContent = opt.text;
      item.appendChild(label);
      if (opt.selected) {
        const tick = document.createElement("span");
        tick.className = "sel-tick";
        tick.textContent = "✓";
        item.appendChild(tick);
      }
      item.addEventListener("click", (e) => {
        e.stopPropagation();
        if (select.value !== opt.value) {
          select.value = opt.value;
          select.dispatchEvent(new Event("input", { bubbles: true }));
          select.dispatchEvent(new Event("change", { bubbles: true }));
        }
        close();
      });
      box.appendChild(item);
    }
    document.body.appendChild(box);

    const gap = 6;
    const below = window.innerHeight - rect.bottom - gap - 8;
    const above = rect.top - gap - 8;
    const wanted = Math.min(box.scrollHeight, 320);
    const up = below < Math.min(wanted, 200) && above > below;
    const max = Math.max(120, Math.min(320, up ? above : below));
    box.style.maxHeight = `${max}px`;
    box.style.left = `${Math.max(8, Math.min(rect.left, window.innerWidth - rect.width - 8))}px`;
    box.style.width = `${rect.width}px`;
    if (up) box.style.bottom = `${window.innerHeight - rect.top + gap}px`;
    else box.style.top = `${rect.bottom + gap}px`;
    box.querySelector<HTMLElement>(".sel-item.on")?.scrollIntoView({ block: "nearest" });
    pop = box;
    unregister = registerBackHandler(close);
  };

  const intercept = (e: Event) => {
    const target = e.target as Element | null;
    const select = target?.closest?.("select") as HTMLSelectElement | null;
    if (!select || select.multiple || select.disabled) return;
    e.preventDefault();
    e.stopPropagation();
    if (e.type === "click") {
      if (owner === select) close();
      else open(select);
    }
  };
  document.addEventListener("mousedown", intercept, true);
  document.addEventListener("click", intercept, true);

  document.addEventListener(
    "pointerdown",
    (e) => {
      if (pop && !pop.contains(e.target as Node) && !(e.target as Element).closest?.("select")) close();
    },
    true,
  );
  window.addEventListener("scroll", (e) => {
    if (pop && !pop.contains(e.target as Node)) close();
  }, true);
  window.addEventListener("resize", close);
}
