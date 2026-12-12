const dialog = document.querySelector("#editor-dialog");
const openButton = document.querySelector("#open-editor");
const closeButton = document.querySelector("#close-editor");
const passwordForm = document.querySelector("#password-form");
const portfolioForm = document.querySelector("#portfolio-form");
const status = document.querySelector("#editor-status");
let content;

const profileFields = [
    ["name", "이름", true],
    ["introduction", "소개"],
    ["photo", "프로필 사진 경로"],
    ["email", "이메일", false, "email"],
    ["githubUsername", "GitHub 사용자명"],
    ["skillsSummary", "기술 스택"],
    ["certificateSummary", "자격증 요약"]
];
const projectFields = [
    ["title", "프로젝트명", true],
    ["description", "설명", true, "textarea"],
    ["repository", "GitHub 저장소 (소유자/저장소)"],
    ["skills", "사용 기술 (쉼표로 구분)"]
];
const certificateFields = [
    ["name", "자격증명", true],
    ["issuer", "발급기관"],
    ["acquired", "취득일"]
];

function make(tag, className, text) {
    const element = document.createElement(tag);
    if (className) element.className = className;
    if (text) element.textContent = text;
    return element;
}

function field([name, caption, required = false, type = "text"], value = "") {
    const label = make("label");
    label.append(make("span", null, caption));
    const input = make(type === "textarea" ? "textarea" : "input");
    if (input instanceof HTMLInputElement) input.type = type;
    input.name = name;
    input.required = required;
    input.value = Array.isArray(value) ? value.join(", ") : value ?? "";
    label.append(input);
    return label;
}

function renderProfile() {
    const root = document.querySelector("#profile-editor");
    root.replaceChildren(...profileFields.map(definition => field(definition, content[definition[0]])));
}

function renderRows(section, definitions) {
    const root = document.querySelector(`#${section}-editor`);
    root.replaceChildren();
    (content[section] ?? []).forEach((values, index) => {
        const row = make("div", "editor-row");
        const grid = make("div", "editor-grid");
        definitions.forEach(definition => grid.append(field(definition, values[definition[0]])));
        const remove = make("button", "button remove-item", "삭제");
        remove.type = "button";
        remove.addEventListener("click", () => {
            content[section].splice(index, 1);
            renderRows(section, definitions);
        });
        row.append(grid, remove);
        root.append(row);
    });
}

function collect(root) {
    return Object.fromEntries([...root.querySelectorAll("input, textarea")].map(input => [
        input.name,
        input.name === "skills"
            ? input.value.split(",").map(value => value.trim()).filter(Boolean)
            : input.value.trim()
    ]));
}

function collectRows(section) {
    return [...document.querySelectorAll(`#${section}-editor .editor-row`)]
        .map(row => collect(row));
}

async function readError(response, fallback) {
    const body = await response.json().catch(() => ({}));
    return body.message ?? fallback;
}

openButton.addEventListener("click", () => {
    passwordForm.hidden = false;
    portfolioForm.hidden = true;
    passwordForm.reset();
    status.textContent = "";
    dialog.showModal();
    passwordForm.elements.password.focus();
});
closeButton.addEventListener("click", () => dialog.close());
dialog.addEventListener("click", event => {
    if (event.target === dialog) dialog.close();
});

passwordForm.addEventListener("submit", async event => {
    event.preventDefault();
    const submit = passwordForm.querySelector("button");
    submit.disabled = true;
    try {
        const response = await fetch("/edit/login", {
            method: "POST",
            headers: {"Content-Type": "application/json"},
            body: JSON.stringify({password: passwordForm.elements.password.value})
        });
        if (!response.ok) throw new Error(await readError(response, "비밀번호를 확인할 수 없습니다."));
        const contentResponse = await fetch("/edit/content");
        if (!contentResponse.ok) throw new Error(await readError(contentResponse, "포트폴리오를 불러올 수 없습니다."));
        content = await contentResponse.json();
        renderProfile();
        renderRows("projects", projectFields);
        renderRows("certificates", certificateFields);
        passwordForm.hidden = true;
        portfolioForm.hidden = false;
    } catch (error) {
        alert(error.message);
    } finally {
        submit.disabled = false;
    }
});

document.querySelector('[data-add="projects"]').addEventListener("click", () => {
    content.projects.push({title: "", description: "", repository: "", skills: []});
    renderRows("projects", projectFields);
});
document.querySelector('[data-add="certificates"]').addEventListener("click", () => {
    content.certificates.push({name: "", issuer: "", acquired: ""});
    renderRows("certificates", certificateFields);
});

portfolioForm.addEventListener("submit", async event => {
    event.preventDefault();
    const save = portfolioForm.querySelector('[type="submit"]');
    save.disabled = true;
    status.textContent = "저장 중…";
    try {
        Object.assign(content, collect(document.querySelector("#profile-editor")));
        content.projects = collectRows("projects");
        content.certificates = collectRows("certificates");
        const response = await fetch("/edit/content", {
            method: "PUT",
            headers: {"Content-Type": "application/json", "X-Portfolio-Edit": "true"},
            body: JSON.stringify(content)
        });
        if (!response.ok) throw new Error(await readError(response, "저장하지 못했습니다."));
        status.textContent = "저장했습니다. 화면을 갱신합니다.";
        window.location.reload();
    } catch (error) {
        status.textContent = error.message;
    } finally {
        save.disabled = false;
    }
});
