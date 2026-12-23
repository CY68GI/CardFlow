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

public final class WordSummaryAdapter extends BaseAdapter {

    private final LayoutInflater inflater;
    private List<Word> items = Collections.emptyList();

    public WordSummaryAdapter(Context context) {
        inflater = LayoutInflater.from(context);
    }

    public void setItems(List<Word> newItems) {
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
    public Word getItem(int position) {
        return items.get(position);
    }

    @Override
    public long getItemId(int position) {
        return getItem(position).getId();
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.activity_round_complete_item, parent, false);
            holder = new ViewHolder(
                    convertView.findViewById(R.id.round_complete_item_word),
                    convertView.findViewById(R.id.round_complete_item_meaning));
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }
        Word word = getItem(position);
        holder.wordText.setText(word.getWord());
        holder.meaningText.setText(word.getMeaning());
        return convertView;
    }

    private static final class ViewHolder {
        final TextView wordText;
        final TextView meaningText;

        ViewHolder(TextView wordText, TextView meaningText) {
            this.wordText = wordText;
            this.meaningText = meaningText;
        }
    }
}
