// Help content. The same topics are exported as Markdown in docs/help/ for the help-authoring tool.

/** A screenshot inside a help topic. Width and height avoid the page jumping while it loads. */
export interface HelpImage {
  src: string;
  alt: string;
  width: number;
  height: number;
}

/** Part of a topic: an optional heading, then paragraphs, numbered steps and/or an image. */
export interface HelpSection {
  heading?: string;
  paragraphs?: string[];
  steps?: string[];
  image?: HelpImage;
}

/** One help page. `slug` is its URL (/help/<slug>); `keywords` feed the search and the A–Z index. */
export interface HelpTopic {
  slug: string;
  title: string;
  summary: string;
  keywords: string[];
  sections: HelpSection[];
}

/** Every help topic, in the order shown on the help home page. */
export const HELP_TOPICS: HelpTopic[] = [
  {
    slug: 'getting-started',
    title: 'Getting started',
    summary: 'What Tasktioner is and how to add your first task.',
    keywords: ['getting started', 'register', 'sign up', 'first task', 'account', 'welcome'],
    sections: [
      {
        paragraphs: [
          'Tasktioner is a to-do list for your studies, home and work. You write down tasks, give them a due date, group them in categories and tick them off when they are done.',
          'It works in the browser on a computer or a phone, and you can install it like an app.',
        ],
      },
      {
        heading: 'Your first task in three steps',
        steps: [
          'Create an account from the sign-in screen with "Create an account". Pick a username, your email and a password of at least 8 characters.',
          'On the Tasks screen, press "New task" (or the n key on a keyboard).',
          'Write a title, pick a due date if it has one, and press "Add new task".',
        ],
        image: {
          src: 'help/tasks-list.webp',
          alt: 'The Tasks screen with a search box, status filters and a list of tasks',
          width: 390,
          height: 844,
        },
      },
      {
        heading: 'Trying it without an account',
        paragraphs: [
          'A demo account is available: username demo, password demo1234. It already has categories and tasks.',
        ],
      },
    ],
  },
  {
    slug: 'account',
    title: 'Signing in and your account',
    summary:
      'Signing in, why you are sometimes asked to sign in again, signing out and deleting your account.',
    keywords: [
      'login',
      'sign in',
      'password',
      'session',
      'token',
      'expired',
      'sign out',
      'logout',
      'username taken',
      'delete account',
      'remove account',
      'close account',
    ],
    sections: [
      {
        heading: 'Signing in',
        paragraphs: [
          'Enter your username and password and press "Sign in". The eye button shows the password so you can check what you typed.',
          'If the details are wrong you will see "Wrong username or password." Check that Caps Lock is off.',
        ],
      },
      {
        heading: 'Why you have to sign in again',
        paragraphs: [
          'When you sign in, the server gives the app a secure token that proves who you are. The token lasts 8 hours. After that the app shows "Your session has expired" and takes you back to the sign-in screen. Your tasks are safe; just sign in again.',
        ],
      },
      {
        heading: 'Creating an account',
        paragraphs: [
          'Usernames and emails are unique. If someone already uses the one you chose, the form tells you which field to change.',
        ],
      },
      {
        heading: 'Signing out',
        paragraphs: [
          'Open your avatar at the top right, then "Sign out". Do this on shared computers.',
        ],
      },
      {
        heading: 'Deleting your account',
        paragraphs: [
          'Open your avatar at the top right. At the bottom of the Account page, press "Delete my account…", type your password and confirm.',
          'Your account, all your tasks and all your categories are deleted for good; this cannot be undone. The password is asked again so nobody can do it with one click on an unlocked computer.',
        ],
      },
    ],
  },
  {
    slug: 'tasks',
    title: 'Creating and editing tasks',
    summary: 'Adding, changing, completing and deleting tasks.',
    keywords: [
      'new task',
      'add',
      'edit',
      'delete',
      'done',
      'complete',
      'due date',
      'description',
      'shortcut',
    ],
    sections: [
      {
        heading: 'Adding a task',
        steps: [
          'Press "New task".',
          'Type a title (required, up to 120 characters).',
          'Optionally add a description, up to 5 categories and a due date.',
          'Press "Add new task". A message confirms it was added.',
        ],
      },
      {
        heading: 'Marking a task as done',
        paragraphs: [
          'Tick the box on the left of the task. Done tasks move to the end of the list and are crossed out. Untick it to make it pending again.',
        ],
      },
      {
        heading: 'Editing or deleting',
        paragraphs: [
          'Press the pencil to edit a task. The bin button deletes it; the app asks you to confirm first because deleting cannot be undone.',
        ],
      },
      {
        heading: 'Keyboard shortcuts',
        paragraphs: ['On the Tasks screen: / jumps to the search box and n opens a new task.'],
      },
    ],
  },
  {
    slug: 'search',
    title: 'Searching and filtering',
    summary: 'Finding tasks by title, status and category, and what the messages mean.',
    keywords: [
      'search',
      'filter',
      'find',
      'overdue',
      'pending',
      'results',
      'no results',
      'clear filters',
    ],
    sections: [
      {
        heading: 'Search by title',
        paragraphs: [
          'Type in "Search by title". The list updates as you type. Search ignores upper and lower case and looks at titles only, not descriptions.',
        ],
      },
      {
        heading: 'Filters',
        paragraphs: [
          'All shows everything. Pending shows tasks not done yet. Overdue shows pending tasks whose due date has passed; they are marked with a clock and the word "Overdue", for example "Overdue · 2 days late". Done shows finished tasks.',
          'The category menu shows only the tasks in one category. Filters combine with the search.',
        ],
        image: {
          src: 'help/search-overdue.webp',
          alt: 'A search for "pgl" with the Overdue filter selected, showing one result',
          width: 390,
          height: 844,
        },
      },
      {
        heading: 'What the messages mean',
        paragraphs: [
          '"Searching…" means the request is on its way. "3 results for “pgl” in Overdue" tells you how many tasks match. "No tasks match these filters" means nothing matched; press "Clear filters" to see everything again.',
          'The address bar keeps your search, so you can bookmark it or reload the page without losing it.',
        ],
      },
    ],
  },
  {
    slug: 'categories',
    title: 'Categories',
    summary: 'Grouping tasks, choosing a picture and what happens when you delete one.',
    keywords: ['category', 'group', 'picture', 'image', 'tag', 'organise'],
    sections: [
      {
        paragraphs: [
          'Categories group related tasks, such as Study, Home or Work. Each category has a picture that appears next to its tasks, so you can recognise them at a glance.',
          'A task can be in up to 5 categories at once, for example "Buy printer ink" can be in Home and Money.',
        ],
      },
      {
        heading: 'Creating a category',
        steps: ['Open Categories.', 'Write a name and choose a picture.', 'Press "Add category".'],
      },
      {
        heading: 'Deleting a category',
        paragraphs: [
          'Deleting a category never deletes tasks. They simply stop being in that category.',
        ],
      },
    ],
  },
  {
    slug: 'preferences',
    title: 'Profile and preferences',
    summary: 'Avatar, dark or light mode and text size, saved to your account.',
    keywords: [
      'profile',
      'avatar',
      'theme',
      'dark mode',
      'light mode',
      'text size',
      'font size',
      'accessibility',
    ],
    sections: [
      {
        paragraphs: [
          'Open your avatar at the top right. In Preferences you can choose an avatar, the theme (light, dark or the same as your device) and the text size.',
          'Changes show straight away so you can try them. Press "Save preferences" to keep them: they are stored in your account and follow you to any device.',
          'The sun and moon button in the top bar switches quickly between light and dark mode.',
        ],
      },
    ],
  },
  {
    slug: 'calendar',
    title: 'Adding tasks to your calendar',
    summary: 'Export pending tasks with a due date to Google Calendar, Outlook or your phone.',
    keywords: ['calendar', 'export', 'ics', 'google calendar', 'outlook', 'reminder'],
    sections: [
      {
        steps: [
          'On the Tasks screen, filter the list if you only want some tasks.',
          'Press "Add to calendar". A file called tasktioner-tasks.ics downloads.',
          'Open the file, or import it in your calendar app. Each pending task with a due date becomes an all-day event.',
        ],
      },
    ],
  },
  {
    slug: 'offline',
    title: 'Offline use and installing the app',
    summary: 'Reading your tasks without a connection and installing Tasktioner.',
    keywords: ['offline', 'install', 'app', 'pwa', 'connection', 'internet'],
    sections: [
      {
        heading: 'Installing',
        paragraphs: [
          'In Chrome or Edge, use the install button in the address bar. On Android choose "Add to home screen"; on iPhone use Share, then "Add to Home Screen".',
        ],
      },
      {
        heading: 'Without a connection',
        paragraphs: [
          'The app opens even when you are offline and shows the tasks it loaded last time. A banner says "You\'re offline". Adding or changing tasks needs a connection.',
        ],
      },
    ],
  },
  {
    slug: 'messages',
    title: 'Messages and problems',
    summary: 'What each error message means and what to do.',
    keywords: [
      'error',
      'problem',
      'message',
      'troubleshooting',
      'server',
      'not found',
      'connection',
    ],
    sections: [
      {
        paragraphs: [
          '"Can\'t reach the server. Check your connection and try again." The app could not talk to the server. Check your internet, then press "Try again".',
          '"Your session has expired. Please sign in again." Your 8-hour sign-in ended. Sign in again.',
          '"The username … is already taken." Choose a different username when creating an account.',
          '"Give the task a title." Titles are required. Fields with a problem are outlined and explained under the field.',
          '"Something went wrong on the server." The problem is not on your side. Wait a moment and try again.',
          '"Page not found." The address does not exist. Use the links on that page to go back.',
        ],
      },
    ],
  },
];

/** Shown in the "About" box of the help centre. */
export const ABOUT = {
  version: '1.0.0',
  builtWith: 'Angular 22 · Spring Boot 4.2 · Hibernate · MariaDB',
};
