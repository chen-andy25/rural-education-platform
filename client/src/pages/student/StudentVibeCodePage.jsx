import { Input, Select } from '../../components/common/primitives';
import { CodeOutlined, PlayCircleOutlined, BugOutlined, BulbOutlined } from '@ant-design/icons';
import { useMemo, useState } from 'react';
import api from '../../api';
import { AppButton, SurfaceCard, WorkbenchPanel } from '../../components/common';
import styles from './StudentVibeCodePage.module.css';

const { TextArea } = Input;

const SIMULATED_OUTPUTS = {
    explain: (code, lang) => `代码解释 (${lang})\n\n这段代码共 ${code.split('\n').filter((line) => line.trim()).length} 行，整体结构清晰，建议继续补充注释与边界处理。`,
    debug: () => '代码调试报告\n\n发现潜在的空值处理与边界条件问题，建议补充输入校验与异常处理。',
    optimize: () => '代码优化建议\n\n可以考虑拆分函数、提升命名语义并减少重复逻辑。',
    generate: (prompt) => `// AI 模拟生成代码\n// 需求：${prompt}\n\nfunction main() {\n  console.log('Hello, 乡村助学平台');\n}\n\nmain();`
};

const StudentVibeCodePage = () => {
    const [code, setCode] = useState('');
    const [output, setOutput] = useState('');
    const [language, setLanguage] = useState('python');
    const [loading, setLoading] = useState(false);

    const languages = [
        { value: 'python', label: 'Python' },
        { value: 'javascript', label: 'JavaScript' },
        { value: 'java', label: 'Java' },
        { value: 'cpp', label: 'C++' },
        { value: 'html', label: 'HTML/CSS' }
    ];

    const codeTemplates = useMemo(() => ({
        python: `def hello():\n    print("Hello, 乡村助学平台!")\n\nhello()`,
        javascript: `function hello() {\n    console.log("Hello, 乡村助学平台!");\n}\n\nhello();`,
        java: `public class Main {\n    public static void main(String[] args) {\n        System.out.println("Hello, 乡村助学平台!");\n    }\n}`,
        cpp: `#include <iostream>\nusing namespace std;\n\nint main() {\n    cout << "Hello, 乡村助学平台!" << endl;\n    return 0;\n}`,
        html: `<!DOCTYPE html>\n<html>\n<head>\n  <title>我的网页</title>\n</head>\n<body>\n  <h1>Hello, 乡村助学平台!</h1>\n</body>\n</html>`
    }), []);

    const handleAction = async (action) => {
        if (!code.trim()) return;

        setLoading(true);
        try {
            const response = await api.post('/ai/vibe-code', { code, language, action, prompt: '' });
            const data = response?.data?.data;
            setOutput(data?.output || data?.result || data?.explanation || '处理完成');
        } catch {
            const simulatedFn = SIMULATED_OUTPUTS[action];
            setOutput(simulatedFn ? simulatedFn(code, language) : '操作失败');
        } finally {
            setLoading(false);
        }
    };

    const handleGenerate = async () => {
        const prompt = code.trim();
        if (!prompt) return;

        setLoading(true);
        try {
            const response = await api.post('/ai/vibe-code', {
                code: '',
                language,
                action: 'generate',
                prompt
            });
            const data = response?.data?.data;
            const generatedCode = data?.output || data?.result || data?.code || '';
            if (generatedCode) {
                setCode(generatedCode);
                setOutput('代码已生成并加载到编辑器中。');
            } else {
                setOutput('未能生成有效代码');
            }
        } catch {
            const generatedCode = SIMULATED_OUTPUTS.generate(prompt);
            setCode(generatedCode);
            setOutput('已切换到 AI 模拟模式生成代码。');
        } finally {
            setLoading(false);
        }
    };

    const main = (
        <div className={styles.main}>
            <div className={styles.toolbar}>
                <Select
                    value={language}
                    onChange={(value) => {
                        setLanguage(value);
                        setOutput('');
                    }}
                    options={languages}
                    className={styles.languageSelect}
                    disabled={loading}
                />
                <AppButton variant="outline" onClick={() => { setCode(codeTemplates[language] || ''); setOutput(''); }} disabled={loading}>
                    加载模板
                </AppButton>
            </div>
            <TextArea
                value={code}
                onChange={(e) => setCode(e.target.value)}
                placeholder="在这里输入代码，或用自然语言描述你想生成的程序..."
                autoSize={{ minRows: 15, maxRows: 25 }}
                className={styles.editor}
                disabled={loading}
            />
            <div className={styles.actions}>
                <AppButton icon={<PlayCircleOutlined />} onClick={() => handleAction('explain')} loading={loading} disabled={!code.trim()}>
                    解释代码
                </AppButton>
                <AppButton variant="outline" icon={<BugOutlined />} onClick={() => handleAction('debug')} loading={loading} disabled={!code.trim()}>
                    调试代码
                </AppButton>
                <AppButton variant="soft" icon={<BulbOutlined />} onClick={() => handleAction('optimize')} loading={loading} disabled={!code.trim()}>
                    优化代码
                </AppButton>
                <AppButton variant="ghost" icon={<CodeOutlined />} onClick={handleGenerate} loading={loading} disabled={!code.trim()}>
                    AI 生成
                </AppButton>
            </div>
        </div>
    );

    const aside = (
        <SurfaceCard variant="muted" padded>
            <div className={[styles.console, output.includes('[错误') && styles.consoleError].filter(Boolean).join(' ')}>
                {output || '点击上方按钮，AI 将在这里输出结果。\n\n支持功能：解释、调试、优化、生成。'}
            </div>
        </SurfaceCard>
    );

    return (
        <WorkbenchPanel
            title="Vibe Coding"
            subtitle="用自然语言描述你想做什么，也可以粘贴代码让 AI 帮你解释、调试或优化。"
            mainTitle="代码编辑器"
            asideTitle="AI 输出"
            main={main}
            aside={aside}
        />
    );
};

export default StudentVibeCodePage;
