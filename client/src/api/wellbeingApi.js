import api from './index';

export const wellbeingApi = {
    async getSummary() {
        const response = await api.get('/wellbeing/summary');
        return response?.data?.data || null;
    },
    async getAssessments() {
        const response = await api.get('/wellbeing/assessments');
        return response?.data?.data || [];
    },
    async createAssessment(payload) {
        await api.post('/wellbeing/assessment', payload);
    }
};

