package com.example.cardflow;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

public final class WeakWordAdapter extends BaseAdapter {

    private final Context context;
    private final LayoutInflater inflater;
    private final List<WeakWord> items;

    public WeakWordAdapter(Context context, List<WeakWord> items) {
        this.context = context.getApplicationContext();
        this.inflater = LayoutInflater.from(context);
        this.items = new ArrayList<>(items);
    }

    @Override
    public int getCount() {
        return items.size();
    }

    @Override
    public WeakWord getItem(int position) {
        return items.get(position);
    }

    @Override
    public long getItemId(int position) {
        return items.get(position).getWord().getId();
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.activity_weak_word_item, parent, false);
            holder = new ViewHolder(convertView);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        WeakWord item = getItem(position);
        Word word = item.getWord();
        holder.word.setText(word.getWord());

        if (hasText(word.getPhonetic())) {
            holder.phonetic.setText(context.getString(
                    R.string.weak_word_phonetic_format, word.getPhonetic()));
            holder.phonetic.setVisibility(View.VISIBLE);
        } else {
            holder.phonetic.setVisibility(View.GONE);
        }

        if (hasText(word.getPartOfSpeech())) {
            holder.partOfSpeech.setText(context.getString(
                    R.string.weak_word_part_of_speech_format, word.getPartOfSpeech()));
            holder.partOfSpeech.setVisibility(View.VISIBLE);
        } else {
            holder.partOfSpeech.setVisibility(View.GONE);
        }

        int statusRes = item.getStatus() == Rating.UNKNOWN
                ? R.string.rating_unknown
                : R.string.rating_unclear;
        holder.status.setText(context.getString(
                R.string.weak_word_status_format, context.getString(statusRes)));
        holder.meaning.setText(context.getString(
                R.string.weak_word_meaning_format, word.getMeaning()));
        return convertView;
    }

    private static boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private static final class ViewHolder {
        final TextView word;
        final TextView phonetic;
        final TextView partOfSpeech;
        final TextView status;
        final TextView meaning;

        ViewHolder(View root) {
            word = root.findViewById(R.id.weak_item_word);
            phonetic = root.findViewById(R.id.weak_item_phonetic);
            partOfSpeech = root.findViewById(R.id.weak_item_part_of_speech);
            status = root.findViewById(R.id.weak_item_status);
            meaning = root.findViewById(R.id.weak_item_meaning);
        }
    }
}