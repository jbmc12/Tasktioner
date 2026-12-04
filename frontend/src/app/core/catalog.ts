// Pictures the user can choose. The backend stores only the key ("study", "fox"...).

/** A picture the user can choose. The backend stores only `key`; the image is in public/images. */
export interface PictureOption {
  key: string;
  label: string;
}

/** Category pictures. Same keys as the backend's CategoryRequest pattern and the Android app. */
export const CATEGORY_IMAGES: PictureOption[] = [
  { key: 'study', label: 'Study' },
  { key: 'home', label: 'Home' },
  { key: 'work', label: 'Work' },
  { key: 'health', label: 'Health' },
  { key: 'shopping', label: 'Shopping' },
  { key: 'travel', label: 'Travel' },
  { key: 'money', label: 'Money' },
  { key: 'other', label: 'Other' },
];

/** Profile avatars. Same keys as the Android app. */
export const AVATARS: PictureOption[] = [
  { key: 'fox', label: 'Fox' },
  { key: 'owl', label: 'Owl' },
  { key: 'cat', label: 'Cat' },
  { key: 'frog', label: 'Frog' },
  { key: 'panda', label: 'Panda' },
  { key: 'robot', label: 'Robot' },
];

/**
 * @param key a category's picture key
 * @returns the image path; unknown keys fall back to "other" instead of a broken image
 */
export function categoryImageUrl(key: string | null | undefined): string {
  const known = CATEGORY_IMAGES.some((option) => option.key === key);
  return `images/categories/${known ? key : 'other'}.svg`;
}

/**
 * @param key a profile's avatar key
 * @returns the image path; unknown keys fall back to the fox
 */
export function avatarUrl(key: string | null | undefined): string {
  const known = AVATARS.some((option) => option.key === key);
  return `images/avatars/${known ? key : 'fox'}.svg`;
}
