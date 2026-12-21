package com.example.cardflow;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class LearnedWordAdapter extends BaseAdapter {

    private final Context context;
    private final LayoutInflater inflater;
    private List<LearnedWordItem> items = Collections.emptyList();

    public LearnedWordAdapter(Context context) {
        this.context = context;
        this.inflater = LayoutInflater.from(context);
    }

    public void setItems(List<LearnedWordItem> newItems) {
        items = newItems == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(newItems));
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return items.size();
    }

    @Override
    public LearnedWordItem getItem(int position) {
        return items.get(position);
    }

    @Override
    public long getItemId(int position) {
        return getItem(position).getWord().getId();
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.activity_review_word_item, parent, false);
            holder = new ViewHolder(
                    convertView.findViewById(R.id.review_item_word),
                    convertView.findViewById(R.id.review_item_phonetic),
                    convertView.findViewById(R.id.review_item_part_of_speech),
                    convertView.findViewById(R.id.review_item_meaning),
                    convertView.findViewById(R.id.review_item_wrong_count));
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        LearnedWordItem item = getItem(position);
        Word word = item.getWord();
        holder.wordText.setText(word.getWord());
        holder.phoneticText.setText(context.getString(
                R.string.review_phonetic_format, word.getPhonetic()));
        holder.phoneticText.setVisibility(hasText(word.getPhonetic()) ? View.VISIBLE : View.GONE);
        holder.partOfSpeechText.setText(context.getString(
                R.string.review_part_of_speech_format, word.getPartOfSpeech()));
        holder.partOfSpeechText.setVisibility(hasText(word.getPartOfSpeech())
                ? View.VISIBLE : View.GONE);
        holder.meaningText.setText(context.getString(
                R.string.review_meaning_format, word.getMeaning()));
        holder.wrongCountText.setText(context.getString(
                R.string.review_wrong_count_format, item.getWrongCount()));
        return convertView;
    }

    private static boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private static final class ViewHolder {
        final TextView wordText;
        final TextView phoneticText;
        final TextView partOfSpeechText;
        final TextView meaningText;
        final TextView wrongCountText;

        ViewHolder(TextView wordText, TextView phoneticText, TextView partOfSpeechText,
                   TextView meaningText, TextView wrongCountText) {
            this.wordText = wordText;
            this.phoneticText = phoneticText;
            this.partOfSpeechText = partOfSpeechText;
            this.meaningText = meaningText;
            this.wrongCountText = wrongCountText;
        }
    }
}