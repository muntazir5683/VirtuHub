export const SPECIALIZATION_PRESETS = [
  'Backend Developer',
  'Frontend Developer',
  'Full Stack Developer',
  'SQA Engineer',
  'Integration Engineer',
  'UI/UX Designer',
  'DevOps Engineer',
];

export const CUSTOM_SPECIALIZATION = '__custom__';

export function specializationLabel(value) {
  return value || 'Unspecified';
}
