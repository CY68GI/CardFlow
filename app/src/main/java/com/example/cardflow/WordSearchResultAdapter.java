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

public final class WordSearchResultAdapter extends BaseAdapter {

    private final Context context;
    private final LayoutInflater inflater;
    private List<WordSearchItem> items = Collections.emptyList();

    public WordSearchResultAdapter(Context context) {
        this.context = context;
        inflater = LayoutInflater.from(context);
    }

    public void setItems(List<WordSearchItem> newItems) {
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
    public WordSearchItem getItem(int position) {
        return items.get(position);
    }

    @Override
    public long getItemId(int position) {
        return getItem(position).getWordId();
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.activity_search_result_item, parent, false);
            holder = new ViewHolder(
                    convertView.findViewById(R.id.search_item_word),
                    convertView.findViewById(R.id.search_item_phonetic),
                    convertView.findViewById(R.id.search_item_part_of_speech),
                    convertView.findViewById(R.id.search_item_meaning),
                    convertView.findViewById(R.id.search_item_status),
                    convertView.findViewById(R.id.search_item_wrong_count));
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        WordSearchItem item = getItem(position);
        holder.wordText.setText(item.getWord());
        setOptionalLabel(holder.phoneticText, item.getPhonetic(),
                R.string.review_phonetic_format);
        setOptionalLabel(holder.partOfSpeechText, item.getPartOfSpeech(),
                R.string.review_part_of_speech_format);
        holder.meaningText.setText(context.getString(
                R.string.review_meaning_format, item.getMeaning()));
        holder.statusText.setText(item.isMastered()
                ? R.string.search_status_mastered : R.string.search_status_unlearned);
        if (item.getWrongCount() > 0) {
            holder.wrongCountText.setText(context.getString(
                    R.string.review_wrong_count_format, item.getWrongCount()));
            holder.wrongCountText.setVisibility(View.VISIBLE);
        } else {
            holder.wrongCountText.setText("");
            holder.wrongCountText.setVisibility(View.GONE);
        }
        return convertView;
    }

    private void setOptionalLabel(TextView view, String value, int formatResource) {
        if (hasText(value)) {
            view.setText(context.getString(formatResource, value));
            view.setVisibility(View.VISIBLE);
        } else {
            view.setText("");
            view.setVisibility(View.GONE);
        }
    }

    private static boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private static final class ViewHolder {
        final TextView wordText;
        final TextView phoneticText;
        final TextView partOfSpeechText;
        final TextView meaningText;
        final TextView statusText;
        final TextView wrongCountText;

        ViewHolder(TextView wordText, TextView phoneticText, TextView partOfSpeechText,
                   TextView meaningText, TextView statusText, TextView wrongCountText) {
            this.wordText = wordText;
            this.phoneticText = phoneticText;
            this.partOfSpeechText = partOfSpeechText;
            this.meaningText = meaningText;
            this.statusText = statusText;
            this.wrongCountText = wrongCountText;
        }
    }
}
