const form = document.querySelector("[data-feedback-form]");
if (form) {
  const textarea = form.querySelector("#content");
  const counter = document.querySelector("#content-counter");
  const submitButton = form.querySelector("[data-submit-feedback]");
  const maxLength = Number(counter?.dataset.max ?? "2000");

  const updateCounter = () => {
    if (!textarea || !counter) {
      return;
    }
    const normalized = textarea.value.replace(/\r\n/g, "\n").replace(/\r/g, "\n");
    const length = Array.from(normalized).length;
    counter.textContent = `${length.toLocaleString("vi-VN")} / ${maxLength.toLocaleString("vi-VN")} ký tự`;
    counter.classList.toggle("error", length > maxLength);
    counter.classList.toggle("muted", length <= maxLength);
  };

  if (textarea) {
    textarea.addEventListener("input", updateCounter);
    updateCounter();
  }

  let submitted = false;
  form.addEventListener("submit", (event) => {
    if (submitted) {
      event.preventDefault();
      return;
    }
    submitted = true;
    if (submitButton) {
      submitButton.disabled = true;
      submitButton.textContent = "Đang gửi...";
    }
  });

  window.addEventListener("pageshow", () => {
    submitted = false;
    if (submitButton) {
      submitButton.disabled = false;
      submitButton.textContent = "Gửi phản hồi";
    }
  });
}
