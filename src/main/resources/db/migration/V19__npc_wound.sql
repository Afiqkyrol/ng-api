-- The one thing that happened to a person and still drives what they do. NULL for people without a card, and for cards written before this.
ALTER TABLE dt_character
    ADD COLUMN wound TEXT NULL;
