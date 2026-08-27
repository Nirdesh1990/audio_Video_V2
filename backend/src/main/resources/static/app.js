const form = document.getElementById("jobForm");
const generateBtn = document.getElementById("generateBtn");
const progressSection = document.getElementById("progressSection");
const videoSection = document.getElementById("videoSection");
const videoPlayer = document.getElementById("videoPlayer");
const downloadBtn = document.getElementById("downloadBtn");
const historyList = document.getElementById("historyList");
const refreshHistoryBtn = document.getElementById("refreshHistoryBtn");

let pollTimer = null;

form.addEventListener("submit", async (e) => {
  e.preventDefault();
  resetProgress();
  generateBtn.disabled = true;

  const formData = new FormData(form);
  try {
    const res = await fetch("/api/jobs", { method: "POST", body: formData });
    if (!res.ok) {
      const err = await safeJson(res);
      throw new Error(err.message || `Request failed (${res.status})`);
    }
    const data = await res.json();
    progressSection.hidden = false;
    startPolling(data.jobId);
  } catch (err) {
    showError(err.message);
    generateBtn.disabled = false;
  }
});

refreshHistoryBtn.addEventListener("click", loadHistory);

function resetProgress() {
  progressSection.hidden = false;
  videoSection.hidden = true;
  downloadBtn.hidden = true;
  renderProgress({ progress: 0, currentStage: "Queued", status: "PENDING" });
  document.getElementById("errorLabel").hidden = true;
}

function startPolling(jobId) {
  if (pollTimer) clearInterval(pollTimer);
  pollTimer = setInterval(() => fetchStatus(jobId), 2000);
  fetchStatus(jobId);
}

async function fetchStatus(jobId) {
  try {
    const res = await fetch(`/api/jobs/${jobId}/status`);
    if (!res.ok) return;
    const data = await res.json();
    renderProgress(data);

    if (data.status === "COMPLETE" || data.status === "WARNING" || data.status === "FAILED") {
      clearInterval(pollTimer);
      generateBtn.disabled = false;
      if (data.videoAvailable) loadVideo(jobId);
      loadHistory();
    }
  } catch (err) {
    console.error("Status poll failed", err);
  }
}

function renderProgress(data) {
  const fill = document.getElementById("progressFill");
  const label = document.getElementById("progressLabel");
  const stage = document.getElementById("stageLabel");
  const error = document.getElementById("errorLabel");
  const bar = document.getElementById("progressBar");

  const pct = Math.max(0, Math.min(100, data.progress ?? 0));
  fill.style.width = pct + "%";
  label.textContent = pct + "%";
  bar.setAttribute("aria-valuenow", pct);
  stage.textContent = data.currentStage ?? "";

  fill.classList.remove("complete", "failed", "warning");
  if (data.status === "COMPLETE") fill.classList.add("complete");
  else if (data.status === "FAILED") fill.classList.add("failed");
  else if (data.status === "WARNING") fill.classList.add("warning");

  if (data.status === "FAILED" && data.errorMessage) {
    error.hidden = false;
    error.textContent = data.errorMessage;
  } else {
    error.hidden = true;
  }
}

function showError(message) {
  progressSection.hidden = false;
  const error = document.getElementById("errorLabel");
  error.hidden = false;
  error.textContent = message;
}

function loadVideo(jobId) {
  videoPlayer.src = `/api/jobs/${jobId}/video`;
  downloadBtn.href = `/api/jobs/${jobId}/video/download`;
  downloadBtn.hidden = false;
  videoSection.hidden = false;
}

async function loadHistory() {
  const res = await fetch("/api/jobs");
  if (!res.ok) return;
  const jobs = await res.json();
  historyList.innerHTML = "";
  jobs.forEach((job) => {
    const li = document.createElement("li");
    li.innerHTML = `<span>${job.jobId.slice(0, 8)}</span><span>${job.status} (${job.progress}%)</span>`;
    historyList.appendChild(li);
  });
}

async function safeJson(res) {
  try {
    return await res.json();
  } catch {
    return {};
  }
}

loadHistory();
