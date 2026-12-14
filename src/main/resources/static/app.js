const byId = id => document.getElementById(id);
const api = '/api/resume-analyses';
const form = byId('analysis');
const resume = byId('resume');
const files = byId('files');
const error = byId('error');
const results = byId('results');
const download = byId('download');
const fields = {name: '姓名', education: '学历', major: '专业', skills: '技能', projectNames: '项目名称'};
const reviews = {strengths: '优势', gaps: '短板', fitSuggestions: '岗位适配建议'};

function append(parent, tag, text = '') {
    const node = document.createElement(tag);
    node.textContent = text;
    parent.append(node);
    return node;
}

function updateInput() {
    const batch = form.elements.source.value === 'files';
    byId('paste').hidden = batch;
    byId('upload').hidden = !batch;
    byId('jobLabel').hidden = form.elements.mode.value !== 'HR';
    byId('count').textContent = `${resume.value.length.toLocaleString('zh-CN')} 字`;
    byId('clear').hidden = !resume.value;
    byId('sample').hidden = batch || Boolean(resume.value);
    error.textContent = '';
}

function updateQueue() {
    const queue = byId('queue');
    queue.replaceChildren();
    for (const file of files.files) append(queue, 'li', `${file.name} · ${Math.ceil(file.size / 1024)} KB`);
    updateInput();
}

form.oninput = updateInput;
files.onchange = updateQueue;
byId('sample').onclick = () => {
    resume.value = '姓名：林晓\n专业：软件工程\n掌握技能：Java';
    updateInput();
    resume.focus();
};
byId('clear').onclick = () => {
    resume.value = '';
    updateInput();
    resume.focus();
};
const drop = byId('drop');
drop.ondragover = event => {
    event.preventDefault();
    if (!byId('controls').disabled) drop.classList.add('dragging');
};
drop.ondragleave = () => drop.classList.remove('dragging');
drop.ondrop = event => {
    event.preventDefault();
    drop.classList.remove('dragging');
    if (byId('controls').disabled || !event.dataTransfer.files.length) return;
    files.files = event.dataTransfer.files;
    updateQueue();
};
updateQueue();

function display(item) {
    const card = append(results, 'article');
    append(card, 'h3', item.source);
    if (item.error) {
        append(card, 'p', `${item.error.message} · ${item.error.code}`).className = 'failure';
        return;
    }
    const info = append(card, 'dl');
    for (const [key, label] of Object.entries(fields)) {
        const value = item.basics[key];
        append(info, 'dt', label);
        append(info, 'dd', (Array.isArray(value) ? value.join('、') : value) || '【未提及】');
    }
    if (item.hrReview) {
        for (const [key, label] of Object.entries(reviews)) {
            append(card, 'strong', label);
            if (!item.hrReview[key].length) append(card, 'p', '【未提及】');
            for (const review of item.hrReview[key]) {
                append(card, 'p', review.comment);
                append(card, 'blockquote', review.evidence.join('；') || '无原文依据');
            }
        }
    }
    const details = append(card, 'details');
    append(details, 'summary', '查看原文依据');
    const evidence = append(details, 'dl');
    for (const [key, label] of Object.entries(fields)) {
        append(evidence, 'dt', label);
        append(evidence, 'dd', item.basics.evidence[key].join('\n') || '无原文依据');
    }
}

form.onsubmit = async event => {
    event.preventDefault();
    const batch = form.elements.source.value === 'files';
    const mode = form.elements.mode.value;
    const jobDescription = mode === 'HR' ? byId('job').value : '';
    if (batch && !files.files.length) {
        error.textContent = '请先选择 TXT 文件。';
        return;
    }
    if (!batch && Array.from(resume.value.replace(/\s/g, '')).length < 10) {
        error.textContent = '请至少输入 10 个非空白字符。';
        resume.focus();
        return;
    }
    const request = {method: 'POST'};
    if (batch) {
        request.body = new FormData();
        request.body.append('mode', mode);
        request.body.append('jobDescription', jobDescription);
        for (const file of files.files) request.body.append('files', file);
    } else {
        request.headers = {'Content-Type': 'application/json'};
        request.body = JSON.stringify({mode, jobDescription, text: resume.value});
    }
    error.textContent = '';
    byId('controls').disabled = true;
    byId('run').querySelector('span').textContent = '正在分析…';
    results.replaceChildren();
    download.hidden = true;
    byId('empty').hidden = true;
    byId('status').textContent = '正在分析，请稍候…';
    try {
        const response = await fetch(api + (batch ? '/batch' : ''), request);
        const data = await response.json();
        if (!response.ok) {
            error.textContent = data.message || '分析失败，请检查输入后重试。';
            return;
        }
        data.items.forEach(display);
        results.scrollTop = 0;
        const failed = data.items.filter(item => item.error).length;
        byId('status').textContent = `${mode === 'HR' ? 'HR 深度点评' : '简洁提取'} · 成功 ${data.items.length - failed} 份 · 失败 ${failed} 份`;
        download.href = `${api}/${encodeURIComponent(data.analysisId)}/export`;
        download.hidden = false;
        if (matchMedia('(max-width: 850px)').matches) byId('resultTitle').scrollIntoView();
    } catch {
        error.textContent = '未能获取分析结果，请检查服务连接后重试。';
    } finally {
        if (error.textContent) {
            results.replaceChildren();
            byId('empty').hidden = false;
            byId('status').textContent = '';
        }
        byId('controls').disabled = false;
        byId('run').querySelector('span').textContent = '开始分析';
    }
};
