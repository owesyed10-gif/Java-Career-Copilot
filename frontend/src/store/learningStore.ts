import { create } from 'zustand';

interface LearningState {
  completedTaskIds: string[];
  toggleTask: (taskId: string) => void;
}

export const useLearningStore = create<LearningState>((set) => ({
  completedTaskIds: ['gc-compare'],
  toggleTask: (taskId) =>
    set((state) => ({
      completedTaskIds: state.completedTaskIds.includes(taskId)
        ? state.completedTaskIds.filter((id) => id !== taskId)
        : [...state.completedTaskIds, taskId],
    })),
}));
