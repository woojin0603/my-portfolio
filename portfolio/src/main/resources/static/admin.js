const form = document.querySelector("#editor-form");
const status = document.querySelector("#status");
const save = document.querySelector("#save");
const contentUrl = form.dataset.contentUrl;

const profileFields = [
    ["name", "이름", { required: true }],
    ["introduction", "한 줄 소개"],
    ["photo", "프로필 사진 경로", { placeholder: "/images/profile.jpg" }],
    ["email", "이메일", { type: "email" }],
    ["githubUsername", "GitHub 사용자명"],
    ["skillsSummary", "스킬"],
    ["certificateSummary", "보유 자격증 요약"]
];

const sections = [
    ["careers", "경력", [
        ["title", "업무 또는 직무명", { required: true }], ["organization", "기관 또는 회사"],
        ["period", "기간"], ["description", "담당 업무와 결과", { multiline: true }]
    ]],
    ["projects", "프로젝트", [
        ["title", "프로젝트명", { required: true }], ["description", "설명", { multiline: true }],
        ["repository", "GitHub 저장소", { placeholder: "소유자/저장소" }],
        ["skills", "사용 기술", { placeholder: "Java, SQL" }]
    ]],
    ["certificates", "자격증", [
        ["name", "자격증명", { required: true }], ["issuer", "발급 기관"],
        ["acquired", "취득 연월", { placeholder: "2025.06" }]
    ]],
    ["education", "학력", [
        ["program", "전공과 학위", { required: true }], ["school", "학교명"], ["period", "기간"]
    ]]
];

function element(tag, text) {
    const node = document.createElement(tag);
    if (text) node.textContent = text;
    return node;
}

function renderFields(parent, definitions, values) {
    for (const [key, caption, options = {}] of definitions) {
        const label = element("label", caption);
        const input = element(options.multiline ? "textarea" : "input");
        if (!options.multiline) input.type = options.type ?? "text";
        input.name = key;
        input.value = Array.isArray(values[key]) ? values[key].join(", ") : values[key] ?? "";
        input.placeholder = options.placeholder ?? "";
        input.required = options.required ?? false;
        input.maxLength = options.multiline ? 4000 : 256;
        label.append(input);
        parent.append(label);
    }
}

function renderSection([key, title, definitions], values) {
    const group = element("fieldset");
    group.append(element("legend", title));
    const rows = element("div");
    rows.dataset.section = key;
    const add = element("button", "항목 추가");
    add.type = "button";
    add.className = "button";

    function addRow(values) {
        const row = element("div");
        row.className = "editor-row";
        const fields = element("div");
        fields.className = "form-grid";
        renderFields(fields, definitions, values);
        const remove = element("button", "이 항목 제거");
        remove.type = "button";
        remove.className = "button";
        remove.addEventListener("click", () => {
            row.remove();
            add.focus();
        });
        row.append(fields, remove);
        rows.append(row);
        return fields.querySelector("input");
    }

    add.addEventListener("click", () => addRow({}).focus());
    for (const row of values) addRow(row);
    group.append(rows, add);
    document.querySelector("#sections").append(group);
    return rows;
}

function collectFields(parent) {
    return Object.fromEntries(Array.from(parent.querySelectorAll("input, textarea"), input => [
        input.name,
        input.name === "skills"
            ? input.value.split(",").map(value => value.trim()).filter(Boolean)
            : input.value.trim()
    ]));
}

async function initialize() {
    const response = await fetch(contentUrl, { headers: { Accept: "application/json" } });
    if (!response.ok || response.redirected) throw new Error("포트폴리오 정보를 가져올 수 없습니다.");

    const portfolio = await response.json();
    const profile = document.querySelector("#profile-fields");
    renderFields(profile, profileFields, portfolio);
    const groups = sections.map(section => [section[0], renderSection(section, portfolio[section[0]])]);

    form.addEventListener("submit", async event => {
        event.preventDefault();
        save.disabled = true;
        status.textContent = "";
        try {
            const content = collectFields(profile);
            for (const [key, rows] of groups) {
                content[key] = Array.from(rows.children, collectFields);
            }
            const csrfHeader = document.querySelector('[name="csrf-header"]').content;
            const csrfToken = document.querySelector('[name="csrf-token"]').content;
            const result = await fetch(contentUrl, {
                method: "PUT",
                headers: { "Content-Type": "application/json", [csrfHeader]: csrfToken },
                body: JSON.stringify(content)
            });
            if (result.redirected || result.status === 401 || result.status === 403) {
                throw new Error("로그인 상태를 확인해 주세요. 다시 로그인한 뒤 저장할 수 있습니다.");
            }
            if (!result.ok) {
                const details = await result.json().catch(() => ({}));
                throw new Error(details.message ?? "저장에 실패했습니다.");
            }
            status.textContent = "저장했습니다. 공개 화면과 PDF에 반영됩니다.";
        } catch (error) {
            status.textContent = error.message;
        } finally {
            save.disabled = false;
        }
    });
    status.textContent = "";
    form.hidden = false;
}

initialize().catch(error => { status.textContent = error.message; });

